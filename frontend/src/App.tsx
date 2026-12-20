import { useState, useEffect, useCallback } from 'react';
import { Navbar } from './components/Navbar';
import { AuthModal } from './components/AuthModal';
import { RestaurantList } from './components/RestaurantList';
import { RestaurantMenu } from './components/RestaurantMenu';
import { CartView } from './components/CartView';
import { OrderConfirmation } from './components/OrderConfirmation';
import { OrderHistory } from './components/OrderHistory';
import { User, Restaurant, MenuItem, Cart, Order, RegisterPayload, CreateOrderPayload } from './types';
import { api } from './services/api';
import { Check, AlertCircle, Info } from 'lucide-react';
import './App.css';

type Toast = { id: number; type: 'success' | 'error' | 'info'; message: string };

export function App() {
  const [activeTab, setActiveTab] = useState<'restaurants' | 'menu' | 'cart' | 'orders'>('restaurants');
  const [activeUser, setActiveUser] = useState<User | null>(null);
  const [restaurants, setRestaurants] = useState<Restaurant[]>([]);
  const [loadingRestaurants, setLoadingRestaurants] = useState(true);
  const [selectedRestaurant, setSelectedRestaurant] = useState<Restaurant | null>(null);
  const [menuItems, setMenuItems] = useState<MenuItem[]>([]);
  const [cart, setCart] = useState<Cart | null>(null);
  const [orders, setOrders] = useState<Order[]>([]);
  const [latestOrder, setLatestOrder] = useState<Order | null>(null);

  const [authModalMode, setAuthModalMode] = useState<'login' | 'register' | null>(null);
  const [toasts, setToasts] = useState<Toast[]>([]);

  const pushToast = useCallback((message: string, type: Toast['type'] = 'info') => {
    const id = Date.now() + Math.floor(Math.random() * 1000);
    setToasts((prev) => [...prev, { id, type, message }]);
    setTimeout(() => {
      setToasts((prev) => prev.filter((t) => t.id !== id));
    }, 3400);
  }, []);

  const loadRestaurants = useCallback(async () => {
    setLoadingRestaurants(true);
    try {
      const list = await api.getRestaurants();
      setRestaurants(list);
    } catch (err) {
      pushToast(err instanceof Error ? err.message : 'Could not load kitchens.', 'error');
    } finally {
      setLoadingRestaurants(false);
    }
  }, [pushToast]);

  const loadUserData = useCallback(async () => {
    try {
      const [userCart, userOrders] = await Promise.all([api.getMyCart(), api.getMyOrders()]);
      setCart(userCart);
      setOrders(userOrders);
    } catch {
      setCart(null);
      setOrders([]);
    }
  }, []);

  useEffect(() => {
    let mounted = true;
    (async () => {
      await loadRestaurants();
      try {
        const me = await api.getCurrentUser();
        if (mounted && me) {
          setActiveUser(me);
        }
      } catch {
        // Stay signed out cleanly
      }
    })();
    return () => {
      mounted = false;
    };
  }, [loadRestaurants]);

  useEffect(() => {
    if (activeUser) {
      loadUserData();
    } else {
      setCart(null);
      setOrders([]);
    }
  }, [activeUser, loadUserData]);

  const handleLogin = async (email: string, password: string) => {
    const user = await api.login(email, password);
    setActiveUser(user);
    setLatestOrder(null);
    pushToast(`Welcome back, ${user.name.split(' ')[0]}.`, 'success');
  };

  const handleRegister = async (payload: RegisterPayload) => {
    const user = await api.register(payload);
    setActiveUser(user);
    setLatestOrder(null);
    pushToast(`Account created. Welcome, ${user.name.split(' ')[0]}!`, 'success');
  };

  const handleLogout = async () => {
    try {
      await api.logout();
    } catch {
      // Clear client state regardless
    }
    setActiveUser(null);
    setCart(null);
    setOrders([]);
    setLatestOrder(null);
    setActiveTab('restaurants');
    pushToast('Signed out.', 'info');
  };

  const handleSelectRestaurant = async (restaurant: Restaurant) => {
    setSelectedRestaurant(restaurant);
    try {
      const items = await api.getMenuItems(restaurant.id);
      setMenuItems(items);
      setActiveTab('menu');
      window.scrollTo({ top: 0, behavior: 'smooth' });
    } catch (err) {
      pushToast(err instanceof Error ? err.message : 'Could not load menu.', 'error');
    }
  };

  const handleAddToCart = async (menuItem: MenuItem) => {
    if (!activeUser) {
      setAuthModalMode('login');
      pushToast('Sign in to add dishes to your bag.', 'info');
      return;
    }
    try {
      const updated = await api.addToMyCart(menuItem.id, 1);
      setCart(updated);
      pushToast(`Added ${menuItem.name} to your bag.`, 'success');
    } catch (err) {
      pushToast(err instanceof Error ? err.message : 'Could not add dish.', 'error');
    }
  };

  const handleUpdateCartQuantity = async (cartItemId: number, quantity: number) => {
    if (!activeUser) return;
    try {
      const updated = await api.updateMyCartItem(cartItemId, quantity);
      setCart(updated);
    } catch (err) {
      pushToast(err instanceof Error ? err.message : 'Could not update bag.', 'error');
    }
  };

  const handleRemoveCartItem = async (cartItemId: number) => {
    if (!activeUser) return;
    try {
      const updated = await api.removeMyCartItem(cartItemId);
      setCart(updated);
      pushToast('Removed item from bag.', 'info');
    } catch (err) {
      pushToast(err instanceof Error ? err.message : 'Could not remove item.', 'error');
    }
  };

  const handleClearCart = async () => {
    if (!activeUser) return;
    try {
      await api.clearMyCart();
      const refreshed = await api.getMyCart();
      setCart(refreshed);
      pushToast('Bag cleared.', 'info');
    } catch (err) {
      pushToast(err instanceof Error ? err.message : 'Could not clear bag.', 'error');
    }
  };

  const handlePlaceOrder = async (payload: CreateOrderPayload) => {
    const placed = await api.createOrder(payload);
    setLatestOrder(placed);
    await loadUserData();
    pushToast(`Order #${placed.id} placed.`, 'success');
  };

  const handleCancelOrder = async (orderId: number) => {
    try {
      const cancelled = await api.cancelOrder(orderId);
      if (latestOrder && latestOrder.id === orderId) {
        setLatestOrder(cancelled);
      }
      await loadUserData();
      pushToast(`Order #${orderId} cancelled.`, 'info');
    } catch (err) {
      pushToast(err instanceof Error ? err.message : 'Could not cancel order.', 'error');
    }
  };

  const handleCreateRestaurant = async (restaurantData: Partial<Restaurant>) => {
    const created = await api.createRestaurant(restaurantData);
    await loadRestaurants();
    pushToast(`${created.name} is now listed.`, 'success');
  };

  const handleCreateMenuItem = async (restaurantId: number, itemData: Partial<MenuItem>) => {
    const created = await api.createMenuItem(restaurantId, itemData);
    const updated = await api.getMenuItems(restaurantId);
    setMenuItems(updated);
    pushToast(`Added ${created.name} to the menu.`, 'success');
  };

  const handleDeleteMenuItem = async (id: number) => {
    if (!selectedRestaurant) return;
    try {
      await api.deleteMenuItem(id);
      const updated = await api.getMenuItems(selectedRestaurant.id);
      setMenuItems(updated);
      pushToast('Dish removed from menu.', 'info');
    } catch (err) {
      pushToast(err instanceof Error ? err.message : 'Could not remove dish.', 'error');
    }
  };

  const totalCartCount = cart?.items?.reduce((sum, item) => sum + item.quantity, 0) || 0;
  const totalCartAmount = cart?.total || 0;

  return (
    <div className="app">
      <Navbar
        activeTab={activeTab}
        setActiveTab={(tab) => {
          setActiveTab(tab);
          setLatestOrder(null);
        }}
        cartCount={totalCartCount}
        cartTotal={totalCartAmount}
        activeUser={activeUser}
        onLoginClick={() => setAuthModalMode('login')}
        onLogoutClick={handleLogout}
      />

      <main className="container main-content">
        {latestOrder ? (
          <OrderConfirmation
            order={latestOrder}
            onViewOrders={() => {
              setLatestOrder(null);
              setActiveTab('orders');
            }}
            onBrowseRestaurants={() => {
              setLatestOrder(null);
              setActiveTab('restaurants');
            }}
            onCancelOrder={handleCancelOrder}
          />
        ) : activeTab === 'menu' && selectedRestaurant ? (
          <RestaurantMenu
            restaurant={selectedRestaurant}
            menuItems={menuItems}
            cart={cart}
            activeUser={activeUser}
            onBack={() => setActiveTab('restaurants')}
            onAddToCart={handleAddToCart}
            onUpdateCartItem={handleUpdateCartQuantity}
            onCreateMenuItem={handleCreateMenuItem}
            onDeleteMenuItem={handleDeleteMenuItem}
          />
        ) : activeTab === 'cart' ? (
          <CartView
            cart={cart}
            activeUser={activeUser}
            onUpdateQuantity={handleUpdateCartQuantity}
            onRemoveItem={handleRemoveCartItem}
            onClearCart={handleClearCart}
            onPlaceOrder={handlePlaceOrder}
            onBrowseRestaurants={() => setActiveTab('restaurants')}
            onSignInClick={() => setAuthModalMode('login')}
          />
        ) : activeTab === 'orders' ? (
          <OrderHistory
            orders={orders}
            activeUser={activeUser}
            onBrowseRestaurants={() => setActiveTab('restaurants')}
            onCancelOrder={handleCancelOrder}
            onSignInClick={() => setAuthModalMode('login')}
          />
        ) : (
          <RestaurantList
            restaurants={restaurants}
            loading={loadingRestaurants}
            activeUser={activeUser}
            onSelectRestaurant={handleSelectRestaurant}
            onCreateRestaurant={handleCreateRestaurant}
          />
        )}
      </main>

      <footer className="site-footer">
        <div className="container footer-inner">
          <span>
            <strong style={{ fontFamily: 'var(--font-display)', color: 'var(--ink)' }}>Dishy.</strong>{' '}
            Local kitchens, ordered directly.
          </span>
          <span>Spring Boot · Spring Security · React &amp; TypeScript</span>
        </div>
      </footer>

      {authModalMode && (
        <AuthModal
          initialMode={authModalMode}
          onClose={() => setAuthModalMode(null)}
          onLogin={handleLogin}
          onRegister={handleRegister}
        />
      )}

      {toasts.length > 0 && (
        <div className="toast-stack" aria-live="polite">
          {toasts.map((t) => (
            <div key={t.id} className={`toast ${t.type}`}>
              {t.type === 'success' ? (
                <Check size={16} />
              ) : t.type === 'error' ? (
                <AlertCircle size={16} />
              ) : (
                <Info size={16} />
              )}
              <span>{t.message}</span>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

export default App;
