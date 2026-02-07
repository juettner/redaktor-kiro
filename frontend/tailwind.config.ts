import type { Config } from 'tailwindcss'

const config: Config = {
  content: [
    './src/pages/**/*.{js,ts,jsx,tsx,mdx}',
    './src/components/**/*.{js,ts,jsx,tsx,mdx}',
    './src/app/**/*.{js,ts,jsx,tsx,mdx}',
  ],
  theme: {
    extend: {
      colors: {
        'gov-blue-dark': '#112e51',
        'gov-blue-medium': '#0071bc',
        'gov-red': '#e31c3d',
        'gov-gray': '#f1f1f1',
        'gov-text': '#212121',
        'gov-success': '#2e8540',
      },
      fontFamily: {
        sans: ['"Source Sans Pro"', '"Helvetica Neue"', 'Helvetica', 'Arial', 'sans-serif'],
      },
      maxWidth: {
        'gov': '1200px',
      },
    },
  },
  plugins: [],
}
export default config
