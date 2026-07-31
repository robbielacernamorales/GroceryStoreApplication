# Google Play Deployment and Release Guide

This guide takes you from local source code to a published Android app on Google Play.

## 1. Production hosting first (required)
Google Play app wrappers need a publicly reachable HTTPS URL.

1. Deploy this Flask app to a Linux server or cloud host.
2. Use one running instance only because the app writes to one Excel file.
3. Ensure persistent storage for:
   - data
   - reports
   - backups
4. Set environment variables from `.env.example`.
5. Serve with Gunicorn behind Nginx (or use Docker).
6. Enable HTTPS with a real domain.

## 2. Server deployment quick path (Ubuntu VM)

1. Install dependencies:
```bash
sudo apt update
sudo apt install -y python3 python3-venv nginx
```

2. Copy project to `/opt/groceryapp` and create venv:
```bash
cd /opt/groceryapp
python3 -m venv .venv
source .venv/bin/activate
pip install -r requirements.txt
```

3. Create `.env` from `.env.example` and set secure values.

4. Start service:
```bash
sudo cp deploy/grocery.service /etc/systemd/system/grocery.service
sudo systemctl daemon-reload
sudo systemctl enable grocery
sudo systemctl start grocery
```

5. Configure Nginx:
```bash
sudo cp deploy/nginx-grocery.conf /etc/nginx/sites-available/grocery
sudo ln -s /etc/nginx/sites-available/grocery /etc/nginx/sites-enabled/grocery
sudo nginx -t
sudo systemctl restart nginx
```

6. Add TLS (Let's Encrypt):
```bash
sudo apt install -y certbot python3-certbot-nginx
sudo certbot --nginx -d your-domain.com
```

## 3. Prepare your PWA quality checklist

1. App loads with HTTPS only.
2. Manifest is valid at `/static/manifest.json`.
3. Service worker loads at `/static/sw.js`.
4. Responsive UI works on Samsung S24 Ultra.
5. All routes work while logged in.
6. Login, inventory, one-shot sales, and reports are verified.

## 4. Convert to Android app (AAB)
Recommended: PWABuilder.

1. Open `https://www.pwabuilder.com/`.
2. Enter your production URL (example: `https://your-domain.com`).
3. Generate Android package.
4. Download the Android App Bundle (`.aab`).
5. Open project in Android Studio if you need branding/icon tweaks.

Alternative: Capacitor wrapper can also be used.

## 5. Google Play Console setup

1. Create Google Play Developer account.
2. Create new app.
3. Upload your signed `.aab` to Internal testing first.
4. Fill required sections:
   - App access (login required)
   - Data safety
   - Privacy policy URL
   - Content rating questionnaire
   - Target audience
5. Add store listing assets:
   - App icon
   - Feature graphic
   - Screenshots (phone required)
   - Short and full descriptions

## 6. Privacy policy minimum
Because your app has login and stores operational data, publish a privacy policy page.
Include:
1. What data is stored (users, inventory, transactions)
2. Where it is stored (server Excel file)
3. Who can access it (authorized store staff)
4. Contact email

## 7. Release flow recommendation

1. Internal testing track
2. Closed testing track
3. Production rollout (start with small percentage)

## 8. Important operational limits

1. Excel file storage is best for small single-store setup.
2. Do not run multiple app instances writing to same workbook.
3. Keep daily backups enabled.
4. For multi-cashier scaling, migrate to a database.
