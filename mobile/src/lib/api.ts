import Constants from 'expo-constants';
import * as SecureStore from 'expo-secure-store';

const API_URL: string = Constants.expoConfig?.extra?.apiUrl ?? '';
const BASE = `${API_URL}/api/v1`;

const KEY_TOKEN = 'fpm.token';
const KEY_REFRESH = 'fpm.refreshToken';

export class ApiError extends Error {
  constructor(message: string, public status: number) {
    super(message);
  }
}

export type User = { id: number; email: string; username: string };

let onSessionExpired: (() => void) | null = null;
export function setSessionExpiredHandler(fn: (() => void) | null) {
  onSessionExpired = fn;
}

export async function getToken() {
  return SecureStore.getItemAsync(KEY_TOKEN);
}

export async function saveTokens(token: string, refreshToken: string) {
  await SecureStore.setItemAsync(KEY_TOKEN, token);
  await SecureStore.setItemAsync(KEY_REFRESH, refreshToken);
}

export async function clearTokens() {
  await SecureStore.deleteItemAsync(KEY_TOKEN);
  await SecureStore.deleteItemAsync(KEY_REFRESH);
}

// Server tra { statusCode, message, data } cho hau het API, rieng /dashboard tra thang object
function unwrap<T>(body: any): T {
  return body && typeof body === 'object' && 'data' in body && 'statusCode' in body ? body.data : body;
}

async function readError(res: Response): Promise<ApiError> {
  let message = `Lỗi máy chủ (${res.status})`;
  try {
    const body = await res.json();
    if (body?.message) message = body.message;
  } catch {}
  return new ApiError(message, res.status);
}

// Refresh token chi dung duoc 1 lan: cac request cung nhan 401 dung chung mot lan refresh
let refreshing: Promise<string | null> | null = null;

async function refreshAccessToken(): Promise<string | null> {
  const refreshToken = await SecureStore.getItemAsync(KEY_REFRESH);
  if (!refreshToken) return null;
  const res = await fetch(`${BASE}/auth/refresh`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ refreshToken }),
  });
  if (!res.ok) {
    // Chi huy phien khi server tu choi; loi mang/500 thi giu phien
    if (res.status === 401 || res.status === 403) {
      await clearTokens();
      onSessionExpired?.();
    }
    return null;
  }
  const data = unwrap<{ token: string; refreshToken: string }>(await res.json());
  await saveTokens(data.token, data.refreshToken ?? refreshToken);
  return data.token;
}

export async function request<T>(path: string, init: RequestInit = {}, retry = true): Promise<T> {
  if (!API_URL) throw new ApiError('Chưa cấu hình API_URL khi build app', 0);
  const token = await getToken();
  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
    // ngrok ban mien phi chen trang canh bao neu thieu header nay
    'ngrok-skip-browser-warning': '1',
    ...(init.headers as Record<string, string>),
  };
  if (token) headers.Authorization = `Bearer ${token}`;

  let res: Response;
  try {
    res = await fetch(`${BASE}${path}`, { ...init, headers });
  } catch {
    throw new ApiError('Không kết nối được máy chủ. Kiểm tra mạng hoặc tunnel backend.', 0);
  }

  if (res.status === 401 && retry && token && !path.startsWith('/auth/')) {
    refreshing ??= refreshAccessToken().finally(() => {
      refreshing = null;
    });
    const newToken = await refreshing;
    if (newToken) return request<T>(path, init, false);
  }
  if (!res.ok) throw await readError(res);
  if (res.status === 204) return undefined as T;
  return unwrap<T>(await res.json());
}

// ── Auth ────────────────────────────────────────────
export async function login(email: string, password: string): Promise<User> {
  const data = await request<{ token: string; refreshToken: string; user: User }>('/auth/login', {
    method: 'POST',
    body: JSON.stringify({ email, password }),
  });
  await saveTokens(data.token, data.refreshToken);
  return data.user;
}

export async function logout() {
  try {
    const refreshToken = await SecureStore.getItemAsync(KEY_REFRESH);
    await request('/auth/logout', {
      method: 'POST',
      body: refreshToken ? JSON.stringify({ refreshToken }) : undefined,
    });
  } catch {}
  await clearTokens();
}

export function getProfile() {
  return request<User>('/users/me');
}

// ── Man hinh chinh ──────────────────────────────────
export type Wallet = {
  id: number;
  name: string;
  type: string;
  balance: number;
  currency: string;
  isActive: boolean;
};

export type Transaction = {
  id: number;
  walletName?: string | null;
  categoryName?: string | null;
  type: 'INCOME' | 'EXPENSE' | 'TRANSFER';
  amount: number;
  note?: string | null;
  description?: string | null;
  transactionDate: string;
};

export type Dashboard = {
  yearMonth?: string;
  summary?: { totalIncome: number; totalExpense: number; netIncome: number; transactionCount: number };
};

export const getWallets = () => request<Wallet[]>('/wallets');
export const getTotalBalance = () => request<number>('/wallets/total-balance');
export const getDashboard = () => request<Dashboard>('/dashboard');
export const getRecentTransactions = (size = 5) =>
  request<{ content: Transaction[] }>(`/transactions?page=0&size=${size}`).then((p) => p.content);
