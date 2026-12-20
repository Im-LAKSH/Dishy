import React, { useState } from 'react';
import { Restaurant, User } from '../types';
import { MapPin, Search, Plus, ArrowRight, X, UtensilsCrossed, AlertCircle } from 'lucide-react';

interface RestaurantListProps {
  restaurants: Restaurant[];
  loading: boolean;
  activeUser: User | null;
  onSelectRestaurant: (restaurant: Restaurant) => void;
  onCreateRestaurant: (restaurant: Partial<Restaurant>) => Promise<void>;
}

export const RestaurantList: React.FC<RestaurantListProps> = ({
  restaurants,
  loading,
  activeUser,
  onSelectRestaurant,
  onCreateRestaurant,
}) => {
  const [searchQuery, setSearchQuery] = useState('');
  const [selectedCuisine, setSelectedCuisine] = useState<string>('All');
  const [showModal, setShowModal] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const [name, setName] = useState('');
  const [cuisine, setCuisine] = useState('');
  const [description, setDescription] = useState('');
  const [address, setAddress] = useState('');
  const [imageUrl, setImageUrl] = useState('');

  const canAddRestaurant = activeUser?.role === 'RESTAURANT_OWNER' || activeUser?.role === 'ADMIN';

  const cuisines = [
    'All',
    ...Array.from(new Set(restaurants.map((r) => r.cuisine).filter((c): c is string => Boolean(c)))),
  ];

  const filtered = restaurants.filter((r) => {
    const q = searchQuery.trim().toLowerCase();
    const matchesSearch =
      !q ||
      r.name.toLowerCase().includes(q) ||
      (r.cuisine && r.cuisine.toLowerCase().includes(q)) ||
      (r.description && r.description.toLowerCase().includes(q)) ||
      (r.address && r.address.toLowerCase().includes(q));
    const matchesCuisine = selectedCuisine === 'All' || r.cuisine === selectedCuisine;
    return matchesSearch && matchesCuisine;
  });

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setFormError(null);
    setSubmitting(true);
    try {
      await onCreateRestaurant({
        name: name.trim(),
        cuisine: cuisine.trim(),
        description: description.trim(),
        address: address.trim(),
        imageUrl:
          imageUrl.trim() ||
          'https://images.unsplash.com/photo-1517248135467-4c7edcad34c4?auto=format&fit=crop&w=1000&q=85',
      });
      setName('');
      setCuisine('');
      setDescription('');
      setAddress('');
      setImageUrl('');
      setShowModal(false);
    } catch (err) {
      setFormError(err instanceof Error ? err.message : 'Could not save kitchen.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <section>
      <div className="discovery-hero">
        <div>
          <p className="hero-eyebrow">Local Dining · Handpicked</p>
          <h1 className="hero-title">
            Warm plates from <em>neighborhood</em> kitchens
          </h1>
          <p className="hero-subtitle">
            Browse menus prepared fresh nearby, build your bag from one kitchen at a time, and order directly to your door.
          </p>
        </div>

        {canAddRestaurant && (
          <button
            className="btn btn-dark"
            onClick={() => {
              setFormError(null);
              setShowModal(true);
            }}
          >
            <Plus size={16} /> List a kitchen
          </button>
        )}
      </div>

      <div className="discovery-toolbar">
        <div className="search-field">
          <Search size={17} className="search-glyph" />
          <input
            type="text"
            placeholder="Search kitchens, cuisines, or streets…"
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            aria-label="Search restaurants"
          />
          {searchQuery && (
            <button
              className="search-clear"
              onClick={() => setSearchQuery('')}
              aria-label="Clear search"
            >
              <X size={13} />
            </button>
          )}
        </div>

        <div className="chip-row" role="tablist" aria-label="Filter by cuisine">
          {cuisines.map((c) => (
            <button
              key={c}
              role="tab"
              aria-selected={selectedCuisine === c}
              className={`chip ${selectedCuisine === c ? 'active' : ''}`}
              onClick={() => setSelectedCuisine(c)}
            >
              {c}
            </button>
          ))}
        </div>
      </div>

      {loading ? (
        <div className="skeleton-grid">
          <div className="skeleton-card" />
          <div className="skeleton-card" />
          <div className="skeleton-card" />
        </div>
      ) : filtered.length === 0 ? (
        <div className="empty-panel">
          <span className="empty-glyph">
            <UtensilsCrossed size={24} />
          </span>
          <h3>No kitchens match that search</h3>
          <p>Try a broader keyword or switch back to all cuisines.</p>
          {(searchQuery || selectedCuisine !== 'All') && (
            <button
              className="btn btn-outline btn-sm"
              onClick={() => {
                setSearchQuery('');
                setSelectedCuisine('All');
              }}
            >
              Reset filters
            </button>
          )}
        </div>
      ) : (
        <div className="restaurant-grid">
          {filtered.map((res) => {
            const isOwner = activeUser && res.ownerId && activeUser.id === res.ownerId;
            return (
              <article
                key={res.id}
                className="restaurant-card"
                role="button"
                tabIndex={0}
                onClick={() => onSelectRestaurant(res)}
                onKeyDown={(e) => {
                  if (e.key === 'Enter' || e.key === ' ') {
                    e.preventDefault();
                    onSelectRestaurant(res);
                  }
                }}
              >
                <div className="restaurant-media">
                  <img
                    src={
                      res.imageUrl ||
                      'https://images.unsplash.com/photo-1517248135467-4c7edcad34c4?auto=format&fit=crop&w=1000&q=85'
                    }
                    alt={res.name}
                    loading="lazy"
                  />
                  {res.cuisine && <span className="media-pill">{res.cuisine}</span>}
                  {isOwner && <span className="media-pill owner-pill">Your kitchen</span>}
                </div>

                <div className="restaurant-info">
                  <div className="restaurant-title-row">
                    <h2 className="restaurant-name">{res.name}</h2>
                  </div>
                  <p className="restaurant-desc">
                    {res.description || 'Thoughtfully prepared dishes made fresh to order.'}
                  </p>
                  <div className="restaurant-spacer" />
                  <div className="restaurant-meta">
                    <span className="meta-location">
                      <MapPin size={14} />
                      {res.address || 'Local neighborhood'}
                    </span>
                    <span className="explore-cue">
                      Menu <ArrowRight size={14} />
                    </span>
                  </div>
                </div>
              </article>
            );
          })}
        </div>
      )}

      {showModal && (
        <div className="modal-backdrop" onClick={() => setShowModal(false)}>
          <div className="modal-card" onClick={(e) => e.stopPropagation()} role="dialog" aria-modal="true">
            <button className="modal-close" onClick={() => setShowModal(false)} aria-label="Close dialog">
              <X size={16} />
            </button>
            <h3 className="modal-title">List a new kitchen</h3>
            <p className="modal-subtitle">Your account will be assigned as the owner of this kitchen.</p>

            {formError && (
              <div className="form-error" role="alert">
                <AlertCircle size={16} style={{ flexShrink: 0 }} />
                <span>{formError}</span>
              </div>
            )}

            <form onSubmit={handleSubmit}>
              <div className="form-group">
                <label htmlFor="res-name">Kitchen name</label>
                <input
                  id="res-name"
                  type="text"
                  required
                  placeholder="e.g. Hearth & Flour"
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                />
              </div>
              <div className="form-row">
                <div className="form-group">
                  <label htmlFor="res-cuisine">Cuisine</label>
                  <input
                    id="res-cuisine"
                    type="text"
                    required
                    placeholder="e.g. Bakery, Thai"
                    value={cuisine}
                    onChange={(e) => setCuisine(e.target.value)}
                  />
                </div>
                <div className="form-group">
                  <label htmlFor="res-address">Street address</label>
                  <input
                    id="res-address"
                    type="text"
                    placeholder="123 Market St"
                    value={address}
                    onChange={(e) => setAddress(e.target.value)}
                  />
                </div>
              </div>
              <div className="form-group">
                <label htmlFor="res-desc">Short story</label>
                <textarea
                  id="res-desc"
                  placeholder="What makes the menu special?"
                  value={description}
                  onChange={(e) => setDescription(e.target.value)}
                />
              </div>
              <div className="form-group">
                <label htmlFor="res-img">Cover image URL (optional)</label>
                <input
                  id="res-img"
                  type="url"
                  placeholder="https://images.unsplash.com/..."
                  value={imageUrl}
                  onChange={(e) => setImageUrl(e.target.value)}
                />
              </div>
              <div className="modal-actions">
                <button type="button" className="btn btn-outline" onClick={() => setShowModal(false)}>
                  Cancel
                </button>
                <button type="submit" disabled={submitting} className="btn btn-primary">
                  {submitting ? 'Saving…' : 'Save kitchen'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </section>
  );
};
