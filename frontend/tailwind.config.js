/** @type {import('tailwindcss').Config} */
export default {
  darkMode: 'class',
  content: ['./index.html', './src/**/*.{js,jsx}'],
  theme: {
    extend: {
      fontFamily: {
        sans: ['Inter', 'system-ui', '-apple-system', 'BlinkMacSystemFont', 'Segoe UI', 'sans-serif'],
        mono: ['JetBrains Mono', 'ui-monospace', 'SFMono-Regular', 'monospace'],
      },
      colors: {
        navy: {
          50: '#f0f4fa',
          100: '#dce5f2',
          200: '#bfd0e8',
          300: '#93b0d9',
          400: '#6088c5',
          500: '#3d68ac',
          600: '#2d5190',
          700: '#254275',
          800: '#1f3660',
          900: '#0f1e3d',
          950: '#081226',
        },
        brand: {
          50: '#eef2ff',
          100: '#e0e7ff',
          200: '#c7d2fe',
          300: '#a5b4fc',
          400: '#818cf8',
          500: '#6366f1',
          600: '#4f46e5',
          700: '#4338ca',
          800: '#3730a3',
          900: '#312e81',
          950: '#1e1b4b',
        },
        surface: {
          light: '#f6f8fc',
          card: '#ffffff',
          dark: '#070e1d',
          darkCard: '#0e1930',
        },
      },
      boxShadow: {
        card: '0 1px 2px rgba(15, 30, 61, 0.04), 0 4px 14px rgba(15, 30, 61, 0.04)',
        elevated: '0 12px 32px -8px rgba(15, 30, 61, 0.14), 0 4px 12px -4px rgba(15, 30, 61, 0.06)',
        glow: '0 0 0 1px rgba(99, 102, 241, 0.2), 0 8px 24px -6px rgba(79, 70, 229, 0.35)',
      },
      keyframes: {
        'fade-in': {
          from: { opacity: '0', transform: 'translateY(6px)' },
          to: { opacity: '1', transform: 'translateY(0)' },
        },
        'slide-in-right': {
          from: { opacity: '0', transform: 'translateX(16px)' },
          to: { opacity: '1', transform: 'translateX(0)' },
        },
        shimmer: {
          '0%': { backgroundPosition: '-200% 0' },
          '100%': { backgroundPosition: '200% 0' },
        },
      },
      animation: {
        'fade-in': 'fade-in 0.28s ease-out both',
        'slide-in-right': 'slide-in-right 0.22s ease-out both',
        shimmer: 'shimmer 1.6s linear infinite',
      },
    },
  },
  plugins: [],
};
