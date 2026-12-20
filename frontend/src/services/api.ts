import {
  Restaurant,
  MenuItem,
  User,
  Cart,
  Order,
  RegisterPayload,
  CreateOrderPayload,
} from '../types';

const API_BASE_URL = '/api';

export class ApiError extends Error {
  status: number;
  details?: Record<string, string>;

  constructor(message: string, status: number, details?: Record<string, string>) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.details = details;
  }
}

async function handleResponse<T>(response: Response): Promise<T> {
  if (!response.ok) {
    const errorText = await response.text();
    let message = `Request failed (${response.status})`;
    let details: Record<string, string> | undefined;
    try {
      const json = JSON.parse(errorText);
      if (json.details && typeof json.details === 'object') {
        details = json.details;
        const firstDetail = Object.values(json.details)[0];
        if (typeof firstDetail === 'string') {
          message = firstDetail;
        } else if (json.message) {
          message = json.message;
        }
      } else if (json.message) {
        message = json.message;
      }
    } catch {
      if (errorText) message = errorText;
    }
    throw new ApiError(message, response.status, details);
  }
  if (response.status === 204) return undefined as T;
  return response.json();
}

function getCookie(name: string): string | null {
  const match = document.cookie.match(new RegExp(`(?:^|; )${name}=([^;]*)`));
  return match ? decodeURIComponent(match[1]) : null;
}

function request(path: string, init: RequestInit = {}): Promise<Response> {
  const method = (init.method || 'GET').toUpperCase();
  const isMutating = method !== 'GET' && method !== 'HEAD' && method !== 'OPTIONS';
  const csrfToken = isMutating ? getCookie('XSRF-TOKEN') : null;

  return fetch(`${API_BASE_URL}${path}`, {
    ...init,
    credentials: 'include',
    headers: {
      ...(init.body ? { 'Content-Type': 'application/json' } : {}),
      ...(csrfToken ? { 'X-XSRF-TOKEN': csrfToken } : {}),
      ...(init.headers || {}),
    },
  });
}

export const api = {
  // Health Check
  getHealth: async (): Promise<{ status: string; message: string }> => {
    const res = await request('/health');
    return handleResponse(res);
  },

  // Authentication
  getCurrentUser: async (): Promise<User | null> => {
    const res = await request('/auth/me');
    if (res.status === 401) return null;
    return handleResponse(res);
  },

  login: async (email: string, password: string): Promise<User> => {
    const res = await request('/auth/login', {
      method: 'POST',
      body: JSON.stringify({ email, password }),
    });
    return handleResponse(res);
  },

  register: async (payload: RegisterPayload): Promise<User> => {
    const res = await request('/auth/register', {
      method: 'POST',
      body: JSON.stringify(payload),
    });
    return handleResponse(res);
  },

  logout: async (): Promise<void> => {
    const res = await request('/auth/logout', { method: 'POST' });
    return handleResponse(res);
  },

  // Restaurants
  getRestaurants: async (): Promise<Restaurant[]> => {
    const res = await request('/restaurants');
    return handleResponse(res);
  },

  getRestaurantById: async (id: number): Promise<Restaurant> => {
    const res = await request(`/restaurants/${id}`);
    return handleResponse(res);
  },

  createRestaurant: async (restaurant: Partial<Restaurant>): Promise<Restaurant> => {
    const res = await request('/restaurants', {
      method: 'POST',
      body: JSON.stringify(restaurant),
    });
    return handleResponse(res);
  },

  // Menu Items
  getMenuItems: async (restaurantId: number): Promise<MenuItem[]> => {
    const res = await request(`/restaurants/${restaurantId}/menu-items`);
    return handleResponse(res);
  },

  createMenuItem: async (restaurantId: number, item: Partial<MenuItem>): Promise<MenuItem> => {
    const res = await request(`/restaurants/${restaurantId}/menu-items`, {
      method: 'POST',
      body: JSON.stringify(item),
    });
    return handleResponse(res);
  },

  updateMenuItem: async (id: number, item: Partial<MenuItem>): Promise<MenuItem> => {
    const res = await request(`/menu-items/${id}`, {
      method: 'PUT',
      body: JSON.stringify(item),
    });
    return handleResponse(res);
  },

  deleteMenuItem: async (id: number): Promise<void> => {
    const res = await request(`/menu-items/${id}`, { method: 'DELETE' });
    return handleResponse(res);
  },

  // Cart (always scoped to the authenticated session user)
  getMyCart: async (): Promise<Cart> => {
    const res = await request('/carts/me');
    return handleResponse(res);
  },

  addToMyCart: async (menuItemId: number, quantity: number = 1): Promise<Cart> => {
    const res = await request('/carts/me/items', {
      method: 'POST',
      body: JSON.stringify({ menuItemId, quantity }),
    });
    return handleResponse(res);
  },

  updateMyCartItem: async (cartItemId: number, quantity: number): Promise<Cart> => {
    const res = await request(`/carts/me/items/${cartItemId}`, {
      method: 'PUT',
      body: JSON.stringify({ quantity }),
    });
    return handleResponse(res);
  },

  removeMyCartItem: async (cartItemId: number): Promise<Cart> => {
    const res = await request(`/carts/me/items/${cartItemId}`, { method: 'DELETE' });
    return handleResponse(res);
  },

  clearMyCart: async (): Promise<void> => {
    const res = await request('/carts/me', { method: 'DELETE' });
    return handleResponse(res);
  },

  // Orders (always scoped to the authenticated session user)
  createOrder: async (payload: CreateOrderPayload): Promise<Order> => {
    const res = await request('/orders', {
      method: 'POST',
      body: JSON.stringify(payload),
    });
    return handleResponse(res);
  },

  getMyOrders: async (): Promise<Order[]> => {
    const res = await request('/orders/me');
    return handleResponse(res);
  },

  cancelOrder: async (orderId: number): Promise<Order> => {
    const res = await request(`/orders/${orderId}/cancel`, { method: 'PUT' });
    return handleResponse(res);
  },
};
