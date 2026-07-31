# Gina's Sari-Sari Store System

A Flask web system for inventory, sales tracking, and Excel-based reporting.

## Features
- Login and user management
- Inventory management (item name, quantity, cost price, selling price)
- One-shot multi-item sales entry (save many lines in a single submit)
- Low-stock threshold prompts
- Sales recording with stock validation
- Daily, weekly, monthly revenue reports (gross, COGS, net)
- Inventory list report export
- Installable mobile app experience (PWA) for Android phones such as Samsung S24 Ultra
- Excel-only data persistence

## Default Admin Account
- Username: yongsheng
- Password: yongsheng

## Data Storage
- Workbook: data/store_data.xlsx (default)
- Report exports: reports
- Backups: backups

## Setup
1. Open a terminal in the project root
2. Create venv and install packages:

```powershell
python -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
```

3. Start the app:

```powershell
python app.py
```

4. Open browser:
- http://127.0.0.1:5000

## Production Setup (for Android/Google Play)
1. Configure environment variables using `.env.example`.
2. Run production server with Gunicorn:

```bash
gunicorn --workers 1 --threads 4 --bind 0.0.0.0:8000 wsgi:app
```

3. Put Nginx in front of Gunicorn and enable HTTPS.
4. Use one app instance only while using Excel storage.

## Publish to Google Play
1. Deploy app publicly over HTTPS (not localhost).
2. Generate Android `.aab` from your hosted PWA using PWABuilder.
3. Upload `.aab` to Google Play Console and complete store requirements.
4. Full checklist: `docs/GOOGLE_PLAY_RELEASE_GUIDE.md`

## Notes
- This system uses only Excel files for data, as requested.
- You can add additional users from the Users module after logging in as admin.
- On Samsung S24 Ultra, open the site in Chrome and use "Add to Home screen" to install it like an app.
