/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,jsx}'],
  darkMode: 'class',
  theme: {
    extend: {
      fontFamily: {
        display: ['"Bricolage Grotesque Variable"', '"Bricolage Grotesque"', 'ui-sans-serif', 'system-ui', 'sans-serif'],
        sans: ['"Instrument Sans"', 'ui-sans-serif', 'system-ui', 'sans-serif'],
      },
      colors: {
        ink: { 950: '#070b1c', 900: '#0b1230', 800: '#111a40', 700: '#1a2552', 600: '#27336b' },
        royal: { 300: '#b4a2ff', 400: '#9479ff', 500: '#7a57ff', 600: '#6540f0', 700: '#5230cc' },
        volt: { 400: '#4d9bff', 500: '#2d7bff', 600: '#1a62e6' },
      },
      boxShadow: {
        glow: '0 10px 40px -12px rgba(122,87,255,0.55)',
        card: '0 1px 2px rgba(10,15,40,0.06), 0 8px 24px -12px rgba(10,15,40,0.12)',
      },
      keyframes: {
        shimmer: { '100%': { transform: 'translateX(100%)' } },
        drift: { '0%,100%': { transform: 'translateY(0)' }, '50%': { transform: 'translateY(-6px)' } },
      },
      animation: { shimmer: 'shimmer 1.6s infinite', drift: 'drift 6s ease-in-out infinite' },
    },
  },
  plugins: [],
}
