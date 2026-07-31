import os
from datetime import datetime

from flask import Flask, flash, redirect, render_template, request, send_file, session, url_for
from werkzeug.security import check_password_hash, generate_password_hash

from .auth import admin_required, login_required
from .config import CONFIG
from .excel_store import ExcelStore
from .reporting import export_inventory_report, export_revenue_report, period_bounds


store = ExcelStore(
    workbook_path=CONFIG.workbook_path,
    reports_dir=CONFIG.reports_dir,
    backups_dir=CONFIG.backups_dir,
    default_threshold=CONFIG.default_threshold,
    store_name=CONFIG.store_name,
)


def _seed_default_admin():
    if not store.get_user("yongsheng"):
        store.add_user(
            username="yongsheng",
            password_hash=generate_password_hash("yongsheng"),
            role="admin",
            is_active="yes",
        )


_seed_default_admin()


def _migrate_store_name():
    current = store.get_setting("store_name")
    if current in {"Yong Shengs Grocery Store", "Yong Sheng Grocery Store"}:
        store.set_setting("store_name", CONFIG.store_name)


_migrate_store_name()


def create_app():
    app = Flask(__name__, template_folder="../templates", static_folder="../static")
    app.secret_key = CONFIG.secret_key
    app.config["SESSION_COOKIE_HTTPONLY"] = True
    app.config["SESSION_COOKIE_SAMESITE"] = "Lax"
    app.config["SESSION_COOKIE_SECURE"] = os.getenv("GROCERY_SESSION_SECURE", "0").strip() in {"1", "true", "yes", "on"}

    @app.context_processor
    def inject_globals():
        current_user = session.get("username", "")
        return {
            "store_name": store.get_setting("store_name") or CONFIG.store_name,
            "current_user": current_user,
            "user_role": session.get("role", ""),
            "threshold": store.get_threshold(),
            "low_stock_count": len(store.low_stock_items()),
        }

    @app.route("/", methods=["GET", "POST"])
    def login():
        if session.get("username"):
            return redirect(url_for("dashboard"))

        if request.method == "POST":
            username = (request.form.get("username") or "").strip()
            password = request.form.get("password") or ""
            user = store.get_user(username)

            if user and str(user.get("is_active", "yes")).lower() == "yes":
                if check_password_hash(str(user["password_hash"]), password):
                    session["username"] = user["username"]
                    session["role"] = user.get("role", "staff")
                    store.update_user_last_login(username)
                    store.log_audit(username, "login", "success", "User logged in.")
                    return redirect(url_for("dashboard"))

            store.log_audit(username, "login", "failed", "Invalid credentials.")
            flash("Invalid username or password.", "danger")

        return render_template("login.html")

    @app.route("/logout")
    @login_required
    def logout():
        username = session.get("username", "")
        store.log_audit(username, "logout", "success", "User logged out.")
        session.clear()
        flash("You are signed out.", "info")
        return redirect(url_for("login"))

    @app.route("/dashboard")
    @login_required
    def dashboard():
        periods = {}
        for period in ["daily", "weekly", "monthly"]:
            start, end, _ = period_bounds(period)
            periods[period] = store.get_revenue_summary(start, end)

        inventory = store.inventory_report()
        low_stock = [item for item in inventory if item["low_stock"]]
        top_daily = store.get_top_items(*period_bounds("daily")[:2])
        return render_template(
            "dashboard.html",
            periods=periods,
            inventory_count=len(inventory),
            low_stock=low_stock,
            top_daily=top_daily,
            now=datetime.now(),
        )

    @app.route("/inventory", methods=["GET", "POST"])
    @login_required
    def inventory():
        if request.method == "POST":
            item_name = (request.form.get("item_name") or "").strip()
            category = (request.form.get("category") or "General").strip()

            try:
                quantity = int(request.form.get("quantity", "0"))
                cost_price = float(request.form.get("cost_price", "0"))
                selling_price = float(request.form.get("selling_price", "0"))
            except ValueError:
                flash("Please provide valid numeric values.", "danger")
                return redirect(url_for("inventory"))

            if not item_name:
                flash("Item name is required.", "danger")
            elif quantity < 0 or cost_price < 0 or selling_price < 0:
                flash("Values cannot be negative.", "danger")
            else:
                store.add_inventory_item(item_name, quantity, cost_price, selling_price, category)
                flash("Inventory item added.", "success")

            return redirect(url_for("inventory"))

        items = store.inventory_report()
        return render_template("inventory.html", items=items)

    @app.route("/inventory/update/<item_id>", methods=["POST"])
    @login_required
    def inventory_update(item_id):
        item_name = (request.form.get("item_name") or "").strip()
        category = (request.form.get("category") or "General").strip()
        try:
            cost_price = float(request.form.get("cost_price", "0"))
            selling_price = float(request.form.get("selling_price", "0"))
        except ValueError:
            flash("Invalid price values.", "danger")
            return redirect(url_for("inventory"))

        if not item_name:
            flash("Item name is required.", "danger")
        elif cost_price < 0 or selling_price < 0:
            flash("Price values cannot be negative.", "danger")
        elif store.update_inventory_item(item_id, item_name, cost_price, selling_price, category):
            flash("Inventory item updated.", "success")
        else:
            flash("Item not found.", "danger")
        return redirect(url_for("inventory"))

    @app.route("/inventory/adjust/<item_id>", methods=["POST"])
    @login_required
    def inventory_adjust(item_id):
        try:
            delta_qty = int(request.form.get("delta_qty", "0"))
        except ValueError:
            flash("Stock adjustment must be an integer.", "danger")
            return redirect(url_for("inventory"))

        notes = (request.form.get("notes") or "").strip()
        if delta_qty == 0:
            flash("Adjustment cannot be zero.", "warning")
            return redirect(url_for("inventory"))

        result, message = store.adjust_stock(item_id, delta_qty, session["username"], notes, "PURCHASE" if delta_qty > 0 else "ADJUST")
        flash(message, "success" if result else "danger")
        return redirect(url_for("inventory"))

    @app.route("/sales", methods=["GET", "POST"])
    @login_required
    def sales():
        if request.method == "POST":
            item_ids = request.form.getlist("item_id")
            quantities = request.form.getlist("quantity")
            line_notes = request.form.getlist("line_notes")
            batch_notes = (request.form.get("batch_notes") or "").strip()

            sales_items = []
            for idx, item_id in enumerate(item_ids):
                item_id = (item_id or "").strip()
                if not item_id:
                    continue
                qty_raw = quantities[idx] if idx < len(quantities) else "0"
                note_raw = line_notes[idx] if idx < len(line_notes) else ""
                try:
                    qty_val = int(qty_raw)
                except ValueError:
                    flash("All quantities must be whole numbers.", "danger")
                    return redirect(url_for("sales"))

                sales_items.append({"item_id": item_id, "quantity": qty_val, "notes": note_raw})

            ok, message = store.record_bulk_sale(sales_items, session["username"], batch_notes)
            flash(message, "success" if ok else "danger")
            return redirect(url_for("sales"))

        items = store.inventory_report()
        transactions = sorted(store.list_transactions(), key=lambda t: str(t.get("timestamp", "")), reverse=True)
        return render_template("sales.html", items=items, transactions=transactions[:25])

    @app.route("/reports")
    @login_required
    def reports():
        selected_period = request.args.get("period", "daily")
        if selected_period not in {"daily", "weekly", "monthly"}:
            selected_period = "daily"

        start, end, _ = period_bounds(selected_period)
        summary = store.get_revenue_summary(start, end)
        top_items = store.get_top_items(start, end)
        low_stock_items = store.low_stock_items()
        inventory_rows = store.inventory_report()

        daily = store.get_revenue_summary(*period_bounds("daily")[:2])
        weekly = store.get_revenue_summary(*period_bounds("weekly")[:2])
        monthly = store.get_revenue_summary(*period_bounds("monthly")[:2])

        return render_template(
            "reports.html",
            selected_period=selected_period,
            summary=summary,
            top_items=top_items,
            low_stock_items=low_stock_items,
            inventory_rows=inventory_rows,
            daily=daily,
            weekly=weekly,
            monthly=monthly,
        )

    @app.route("/reports/export/<report_type>")
    @login_required
    def export_report(report_type):
        if report_type in {"daily", "weekly", "monthly"}:
            file_path = export_revenue_report(store, report_type, CONFIG.reports_dir)
            return send_file(file_path, as_attachment=True)
        if report_type == "inventory":
            file_path = export_inventory_report(store, CONFIG.reports_dir)
            return send_file(file_path, as_attachment=True)

        flash("Unknown report type.", "danger")
        return redirect(url_for("reports"))

    @app.route("/users", methods=["GET", "POST"])
    @login_required
    @admin_required
    def users():
        if request.method == "POST":
            username = (request.form.get("username") or "").strip().lower()
            password = request.form.get("password") or ""
            role = request.form.get("role", "staff")
            is_active = "yes" if request.form.get("is_active") == "yes" else "no"

            if not username or not password:
                flash("Username and password are required.", "danger")
            elif len(password) < 6:
                flash("Password must be at least 6 characters.", "danger")
            else:
                created = store.add_user(
                    username=username,
                    password_hash=generate_password_hash(password),
                    role=role,
                    is_active=is_active,
                )
                if created:
                    flash("User created successfully.", "success")
                else:
                    flash("Username already exists.", "danger")
            return redirect(url_for("users"))

        return render_template("users.html", users=store.list_users())

    @app.route("/settings", methods=["GET", "POST"])
    @login_required
    @admin_required
    def settings():
        if request.method == "POST":
            threshold_raw = request.form.get("threshold", "0")
            store_name = (request.form.get("store_name") or CONFIG.store_name).strip()
            try:
                threshold = int(threshold_raw)
            except ValueError:
                flash("Threshold must be an integer.", "danger")
                return redirect(url_for("settings"))

            if threshold < 0:
                flash("Threshold cannot be negative.", "danger")
                return redirect(url_for("settings"))

            store.set_threshold(threshold)
            store.set_setting("store_name", store_name)
            flash("Settings updated.", "success")
            return redirect(url_for("settings"))

        return render_template(
            "settings.html",
            current_store_name=store.get_setting("store_name") or CONFIG.store_name,
            current_threshold=store.get_threshold(),
        )

    @app.route("/backup")
    @login_required
    @admin_required
    def backup():
        backup_path = store.create_backup()
        flash(f"Backup created: {backup_path}", "success")
        return redirect(url_for("dashboard"))

    return app
