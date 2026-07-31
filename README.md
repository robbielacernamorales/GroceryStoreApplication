# Gina's Sari-Sari Store System

A local Flask web system for inventory, sales tracking, and Excel-based reporting.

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
- Workbook: h:/grocerystore/data/yong_sheng_store_data.xlsx
- Report exports: h:/grocerystore/reports
- Backups: h:/grocerystore/backups

## Setup
1. Open a terminal in h:/grocerystore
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

## Notes
- This system uses only Excel files for data, as requested.
- You can add additional users from the Users module after logging in as admin.
- On Samsung S24 Ultra, open the site in Chrome and use "Add to Home screen" to install it like an app.
