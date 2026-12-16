import type { ExpoConfig } from 'expo/config';

// API_URL: URL goc cua backend (vd. https://abc.trycloudflare.com), KHONG kem /api/v1.
// Khi build tren EAS, gia tri lay tu bien moi truong EAS (eas env:create ... --name API_URL).
// Chay local: tao file .env (khong commit) voi API_URL=http://<IP-LAN>:8080
const apiUrl = (process.env.API_URL ?? '').replace(/\/+$/, '');

const config: ExpoConfig = {
  name: 'Hũ Nhà',
  slug: 'fpm-mobile',
  scheme: 'hunha',
  version: '1.0.0',
  orientation: 'portrait',
  icon: './assets/icon.png',
  userInterfaceStyle: 'light',
  ios: {
    supportsTablet: false,
    bundleIdentifier: 'com.ptd.hunha',
    config: {
      // App chi dung HTTPS cua he dieu hanh -> mien khai bao ma hoa, bo qua cau hoi export compliance
      usesNonExemptEncryption: false,
    },
  },
  android: {
    package: 'com.ptd.hunha',
    adaptiveIcon: {
      backgroundColor: '#E6F4FE',
      foregroundImage: './assets/android-icon-foreground.png',
      backgroundImage: './assets/android-icon-background.png',
      monochromeImage: './assets/android-icon-monochrome.png',
    },
  },
  plugins: ['expo-router', 'expo-secure-store'],
  extra: {
    apiUrl,
  },
};

export default config;
