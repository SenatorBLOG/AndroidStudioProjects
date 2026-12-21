# Continent dots

`app/src/main/assets/globe_dots.bin` holds the ~11 500 dots that draw the continents on the
community globe. They come from the website's own map (`frontend/public/geo/countries-110m.json`)
and the same h3 cells as `frontend/src/components/Globe/Globe3D.tsx`, so both globes match.

Each dot is 5 bytes, big-endian: latitude × 100 (int16), longitude × 100 (int16), dot radius in
1/10000 radian (uint8). Regenerate with `node tools/globe-dots.js <website repo>/frontend` from
the `Breathe` folder, after `npm install` in the website's `frontend`.
