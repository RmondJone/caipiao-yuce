import type { Config } from "tailwindcss";

const config: Config = {
  content: [
    "./src/pages/**/*.{js,ts,jsx,tsx,mdx}",
    "./src/components/**/*.{js,ts,jsx,tsx,mdx}",
    "./src/app/**/*.{js,ts,jsx,tsx,mdx}",
  ],
  theme: {
    extend: {
      colors: {
        background: "var(--background)",
        foreground: "var(--foreground)",
        lotto: {
          red: "#e5384f",
          gold: "#f5b942",
          blue: "#3b82f6",
          dark: "#0d0f14",
          card: "#161a22",
          "card-hover": "#1d2230",
          border: "#2a3140",
          muted: "#8b95a7",
        },
      },
    },
  },
  plugins: [],
};
export default config;
