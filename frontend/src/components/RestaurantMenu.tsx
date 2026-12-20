import React, { useState } from 'react';
import { Restaurant, MenuItem, User, Cart } from '../types';
import { ArrowLeft, Plus, Minus, Trash2, MapPin, ChefHat, Leaf, X, AlertCircle, UtensilsCrossed } from 'lucide-react';

interface RestaurantMenuProps {
  restaurant: Restaurant;
  menuItems: MenuItem[];
  cart: Cart | null;
  activeUser: User | null;
  onBack: () => void;
  onAddToCart: (menuItem: MenuItem) => Promise<void>;
  onUpdateCartItem: (cartItemId: number, quantity: number) => Promise<void>;
  onCreateMenuItem: (restaurantId: number, item: Partial<MenuItem>) => Promise<void>;
  onDeleteMenuItem: (id: number) => Promise<void>;
}

const CATEGORY_ORDER = ['Appetizers', 'Mains', 'Beverages', 'Desserts', 'Other'];

export const RestaurantMenu: React.FC<RestaurantMenuProps> = ({
  restaurant,
  menuItems,
  cart,
  activeUser,
  onBack,
  onAddToCart,
  onUpdateCartItem,
  onCreateMenuItem,
  onDeleteMenuItem,
}) => {
  const [selectedCategory, setSelectedCategory] = useState<string>('All');
  const [vegOnly, setVegOnly] = useState(false);

  const [showAddModal, setShowAddModal] = useState(false);
  const [pendingDelete, setPendingDelete] = useState<MenuItem | null>(null);
  const [pendingSwitchItem, setPendingSwitchItem] = useState<MenuItem | null>(null);

  const [formError, setFormError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [price, setPrice] = useState('');
  const [category, setCategory] = useState('Mains');
  const [isVegetarian, setIsVegetarian] = useState(false);
  const [imageUrl, setImageUrl] = useState('');

  const canManageMenu =
    Boolean(activeUser) &&
    (activeUser!.role === 'ADMIN' ||
      (activeUser!.role === 'RESTAURANT_OWNER' && restaurant.ownerId === activeUser!.id));

  const presentCategories = CATEGORY_ORDER.filter((cat) =>
    menuItems.some((item) => (item.category || 'Mains') === cat)
  );
  const extraCategories = Array.from(
    new Set(menuItems.map((i) => i.category || 'Mains').filter((c) => !CATEGORY_ORDER.includes(c)))
  );
  const allCategories = [...presentCategories, ...extraCategories];

  const visibleItems = menuItems.filter((item) => {
    const matchesCat = selectedCategory === 'All' || (item.category || 'Mains') === selectedCategory;
    const matchesVeg = !vegOnly || Boolean(item.isVegetarian);
    return matchesCat && matchesVeg;
  });

  const grouped: Record<string, MenuItem[]> = {};
  visibleItems.forEach((item) => {
    const key = item.category || 'Mains';
    if (!grouped[key]) grouped[key] = [];
    grouped[key].push(item);
  });

  const orderedGroups = [...allCategories, ...Object.keys(grouped)].filter(
    (value, index, self) => self.indexOf(value) === index && grouped[value]?.length
  );

  const findCartItem = (menuItemId: number) =>
    cart?.items?.find((ci) => ci.menuItemId === menuItemId);

  const handleAddAttempt = async (item: MenuItem) => {
    if (
      activeUser &&
      cart &&
      cart.items.length > 0 &&
      cart.restaurantId &&
      cart.restaurantId !== restaurant.id
    ) {
      setPendingSwitchItem(item);
      return;
    }
    await onAddToCart(item);
  };

  const handleConfirmSwitch = async () => {
    if (!pendingSwitchItem) return;
    const target = pendingSwitchItem;
    setPendingSwitchItem(null);
    await onAddToCart(target);
  };

  const handleCreateSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setFormError(null);
    setSubmitting(true);
    try {
      await onCreateMenuItem(restaurant.id, {
        name: name.trim(),
        description: description.trim(),
        price: parseFloat(price),
        category,
        isVegetarian,
        imageUrl:
          imageUrl.trim() ||
          'https://images.unsplash.com/photo-1546069901-ba9599a7e63c?auto=format&fit=crop&w=600&q=80',
        available: true,
      });
      setName('');
      setDescription('');
      setPrice('');
      setCategory('Mains');
      setIsVegetarian(false);
      setImageUrl('');
      setShowAddModal(false);
    } catch (err) {
      setFormError(err instanceof Error ? err.message : 'Could not add dish.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleConfirmDelete = async () => {
    if (!pendingDelete) return;
    const id = pendingDelete.id;
    setPendingDelete(null);
    await onDeleteMenuItem(id);
  };

  return (
    <section>
      <div className="menu-back">
        <button className="btn btn-ghost btn-sm" onClick={onBack}>
          <ArrowLeft size={16} /> All kitchens
        </button>
      </div>

      <div className="menu-hero">
        <div>
          <span className="menu-hero-eyebrow">{restaurant.cuisine || 'Neighborhood Kitchen'}</span>
          <h1 className="menu-hero-title">{restaurant.name}</h1>
          <p className="menu-hero-desc">
            {restaurant.description || 'Prepared fresh to order using quality local ingredients.'}
          </p>
          <div className="menu-hero-meta">
            {restaurant.address && (
              <span>
                <MapPin size={15} /> {restaurant.address}
              </span>
            )}
            {restaurant.ownerName && (
              <span>
                <ChefHat size={15} /> Managed by {restaurant.ownerName}
              </span>
            )}
          </div>

          {canManageMenu && (
            <div className="menu-hero-actions">
              <button
                className="btn btn-dark btn-sm"
                onClick={() => {
                  setFormError(null);
                  setShowAddModal(true);
                }}
              >
                <Plus size={15} /> Add dish
              </button>
            </div>
          )}
        </div>

        <div className="menu-hero-media">
          <img
            src={
              restaurant.imageUrl ||
              'https://images.unsplash.com/photo-1517248135467-4c7edcad34c4?auto=format&fit=crop&w=1000&q=85'
            }
            alt={restaurant.name}
          />
        </div>
      </div>

      <div className="menu-controls">
        <div className="chip-row" role="tablist" aria-label="Menu categories">
          <button
            role="tab"
            aria-selected={selectedCategory === 'All'}
            className={`chip ${selectedCategory === 'All' ? 'active' : ''}`}
            onClick={() => setSelectedCategory('All')}
          >
            All dishes
          </button>
          {allCategories.map((cat) => (
            <button
              key={cat}
              role="tab"
              aria-selected={selectedCategory === cat}
              className={`chip ${selectedCategory === cat ? 'active' : ''}`}
              onClick={() => setSelectedCategory(cat)}
            >
              {cat}
            </button>
          ))}
        </div>

        <button
          type="button"
          className={`veg-toggle ${vegOnly ? 'active' : ''}`}
          onClick={() => setVegOnly((prev) => !prev)}
          aria-pressed={vegOnly}
        >
          <Leaf size={14} /> Vegetarian only
        </button>
      </div>

      {orderedGroups.length === 0 ? (
        <div className="empty-panel">
          <span className="empty-glyph">
            <UtensilsCrossed size={24} />
          </span>
          <h3>{vegOnly ? 'No vegetarian dishes here yet' : 'This menu is still being written'}</h3>
          <p>
            {vegOnly
              ? 'Turn off the vegetarian filter to see the full selection.'
              : canManageMenu
              ? 'Add your first dish to open this kitchen for orders.'
              : 'Check back soon for fresh plates from this kitchen.'}
          </p>
          {vegOnly && (
            <button className="btn btn-outline btn-sm" onClick={() => setVegOnly(false)}>
              Show all dishes
            </button>
          )}
        </div>
      ) : (
        orderedGroups.map((catName) => (
          <div key={catName} className="category-section">
            <div className="category-header">
              <h2 className="category-title">{catName}</h2>
              <span className="category-count">
                {grouped[catName].length} {grouped[catName].length === 1 ? 'dish' : 'dishes'}
              </span>
            </div>

            <div className="dish-grid">
              {grouped[catName].map((item) => {
                const inCart = findCartItem(item.id);
                return (
                  <div key={item.id} className="dish-row">
                    <div className="dish-content">
                      <div className="dish-top">
                        <span
                          className={`diet-mark ${item.isVegetarian ? '' : 'nonveg'}`}
                          title={item.isVegetarian ? 'Vegetarian' : 'Non-vegetarian'}
                        />
                        <h3 className="dish-name">{item.name}</h3>
                      </div>
                      <p className="dish-desc">
                        {item.description || 'Crafted fresh with seasonal ingredients.'}
                      </p>
                      <div className="dish-bottom">
                        <span className="dish-price tabular">${item.price.toFixed(2)}</span>
                        {canManageMenu && (
                          <button
                            type="button"
                            className="dish-owner-delete"
                            onClick={() => setPendingDelete(item)}
                            title="Remove dish"
                          >
                            <Trash2 size={13} /> Remove
                          </button>
                        )}
                      </div>
                    </div>

                    <div className="dish-media-wrap">
                      <img
                        src={
                          item.imageUrl ||
                          'https://images.unsplash.com/photo-1546069901-ba9599a7e63c?auto=format&fit=crop&w=600&q=80'
                        }
                        alt={item.name}
                        loading="lazy"
                      />
                      {inCart ? (
                        <div className="dish-stepper" aria-label={`Quantity for ${item.name}`}>
                          <button
                            type="button"
                            onClick={() => onUpdateCartItem(inCart.id, inCart.quantity - 1)}
                            aria-label={`Decrease quantity of ${item.name}`}
                          >
                            <Minus size={13} />
                          </button>
                          <span className="tabular">{inCart.quantity}</span>
                          <button
                            type="button"
                            onClick={() => onUpdateCartItem(inCart.id, inCart.quantity + 1)}
                            aria-label={`Increase quantity of ${item.name}`}
                          >
                            <Plus size={13} />
                          </button>
                        </div>
                      ) : (
                        <button
                          type="button"
                          className="dish-add-btn"
                          onClick={() => handleAddAttempt(item)}
                        >
                          <Plus size={14} /> Add
                        </button>
                      )}
                    </div>
                  </div>
                );
              })}
            </div>
          </div>
        ))
      )}

      {/* Add Dish Modal */}
      {showAddModal && (
        <div className="modal-backdrop" onClick={() => setShowAddModal(false)}>
          <div className="modal-card" onClick={(e) => e.stopPropagation()} role="dialog" aria-modal="true">
            <button className="modal-close" onClick={() => setShowAddModal(false)} aria-label="Close dialog">
              <X size={16} />
            </button>
            <h3 className="modal-title">Add a dish</h3>
            <p className="modal-subtitle">Listing on {restaurant.name}</p>

            {formError && (
              <div className="form-error" role="alert">
                <AlertCircle size={16} style={{ flexShrink: 0 }} />
                <span>{formError}</span>
              </div>
            )}

            <form onSubmit={handleCreateSubmit}>
              <div className="form-group">
                <label htmlFor="dish-name">Dish name</label>
                <input
                  id="dish-name"
                  type="text"
                  required
                  placeholder="e.g. Cacio e Pepe"
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                />
              </div>

              <div className="form-row">
                <div className="form-group">
                  <label htmlFor="dish-cat">Category</label>
                  <select id="dish-cat" value={category} onChange={(e) => setCategory(e.target.value)}>
                    {CATEGORY_ORDER.map((c) => (
                      <option key={c} value={c}>
                        {c}
                      </option>
                    ))}
                  </select>
                </div>
                <div className="form-group">
                  <label htmlFor="dish-price">Price ($)</label>
                  <input
                    id="dish-price"
                    type="number"
                    step="0.01"
                    min="0.01"
                    required
                    placeholder="14.50"
                    value={price}
                    onChange={(e) => setPrice(e.target.value)}
                  />
                </div>
              </div>

              <div className="form-group">
                <label className="checkbox-row">
                  <input
                    type="checkbox"
                    checked={isVegetarian}
                    onChange={(e) => setIsVegetarian(e.target.checked)}
                  />
                  <span>Vegetarian dish</span>
                </label>
              </div>

              <div className="form-group">
                <label htmlFor="dish-desc">Description</label>
                <textarea
                  id="dish-desc"
                  placeholder="Key ingredients, prep notes, flavor profile…"
                  value={description}
                  onChange={(e) => setDescription(e.target.value)}
                />
              </div>

              <div className="form-group">
                <label htmlFor="dish-img">Photo URL (optional)</label>
                <input
                  id="dish-img"
                  type="url"
                  placeholder="https://images.unsplash.com/..."
                  value={imageUrl}
                  onChange={(e) => setImageUrl(e.target.value)}
                />
              </div>

              <div className="modal-actions">
                <button type="button" className="btn btn-outline" onClick={() => setShowAddModal(false)}>
                  Cancel
                </button>
                <button type="submit" disabled={submitting} className="btn btn-primary">
                  {submitting ? 'Saving…' : 'Save dish'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Switch Kitchen Confirmation Modal */}
      {pendingSwitchItem && (
        <div className="modal-backdrop" onClick={() => setPendingSwitchItem(null)}>
          <div className="modal-card" onClick={(e) => e.stopPropagation()} role="dialog" aria-modal="true">
            <h3 className="modal-title">Start a new bag?</h3>
            <p className="modal-subtitle">
              Your bag currently has items from <strong>{cart?.restaurantName || 'another kitchen'}</strong>.
              Adding <strong>{pendingSwitchItem.name}</strong> from <strong>{restaurant.name}</strong> will replace those items.
            </p>
            <div className="modal-actions">
              <button type="button" className="btn btn-outline" onClick={() => setPendingSwitchItem(null)}>
                Keep current bag
              </button>
              <button type="button" className="btn btn-primary" onClick={handleConfirmSwitch}>
                Replace bag
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Delete Dish Confirmation Modal */}
      {pendingDelete && (
        <div className="modal-backdrop" onClick={() => setPendingDelete(null)}>
          <div className="modal-card" onClick={(e) => e.stopPropagation()} role="dialog" aria-modal="true">
            <h3 className="modal-title">Remove “{pendingDelete.name}”?</h3>
            <p className="modal-subtitle">This dish will be removed from {restaurant.name}'s menu.</p>
            <div className="modal-actions">
              <button type="button" className="btn btn-outline" onClick={() => setPendingDelete(null)}>
                Cancel
              </button>
              <button type="button" className="btn btn-danger" onClick={handleConfirmDelete}>
                Remove dish
              </button>
            </div>
          </div>
        </div>
      )}
    </section>
  );
};
