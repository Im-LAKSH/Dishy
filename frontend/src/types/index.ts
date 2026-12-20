export type UserRole = 'CUSTOMER' | 'RESTAURANT_OWNER' | 'ADMIN';

export interface User {
  id: number;
  name: string;
  email: string;
  role: UserRole;
  address?: string;
  phone?: string;
}

export interface Restaurant {
  id: number;
  name: string;
  description?: string;
  cuisine?: string;
  address?: string;
  imageUrl?: string;
  ownerId?: number;
  ownerName?: string;
}

export interface MenuItem {
  id: number;
  restaurantId: number;
  name: string;
  description?: string;
  price: number;
  imageUrl?: string;
  category?: string;
  isVegetarian?: boolean;
  available?: boolean;
}

export interface CartItem {
  id: number;
  menuItemId: number;
  menuItemName: string;
  price: number;
  quantity: number;
  subtotal: number;
}

export interface Cart {
  id: number;
  userId: number;
  restaurantId?: number;
  restaurantName?: string;
  items: CartItem[];
  total: number;
}

export interface OrderItem {
  id: number;
  menuItemId: number;
  menuItemName: string;
  price: number;
  quantity: number;
  subtotal: number;
}

export interface Order {
  id: number;
  userId: number;
  restaurantId?: number;
  restaurantName?: string;
  status: string;
  totalAmount: number;
  deliveryAddress?: string;
  contactPhone?: string;
  deliveryInstructions?: string;
  createdAt: string;
  items: OrderItem[];
}

export interface RegisterPayload {
  name: string;
  email: string;
  password: string;
  address?: string;
  phone?: string;
}

export interface CreateOrderPayload {
  deliveryAddress: string;
  contactPhone?: string;
  deliveryInstructions?: string;
}
