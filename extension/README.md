# LIFTR AI browser extension

A small toolbar popup for Chrome, Edge and Brave (Manifest V3):

- sign in with your LIFTR account
- see today's water and calories against your goals
- add 250, 500 or 750 ml of water in one click
- search the food list and log a serving to a meal

It uses the same REST API and login (JWT) as the website. Nothing is stored
except your token and the server addresses, in the extension's own storage.

## Install (developer mode)

1. Open `chrome://extensions` (or `edge://extensions`) and turn on **Developer mode**.
2. Click **Load unpacked** and choose this `extension` folder.
3. Pin LIFTR from the puzzle-piece menu and click it.
4. Sign in. Under **Server**, change the API address if your backend isn't at
   `http://localhost:8080` (for example your Render URL).

The backend must allow the extension's origin. Locally that's already the case
(`CORS_ALLOWED_ORIGINS` defaults to `http://localhost:5173,chrome-extension://*`).
In production, add `chrome-extension://<your extension id>` to
`CORS_ALLOWED_ORIGINS`; the id is shown on the extensions page.

It isn't published on the Chrome Web Store.
