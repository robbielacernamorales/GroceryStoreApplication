import os
import shutil
import threading
import uuid
from datetime import datetime

from openpyxl import Workbook, load_workbook


class ExcelStore:
    SHEETS = {
        "Users": ["username", "password_hash", "role", "is_active", "created_at", "last_login"],
        "Inventory": ["item_id", "item_name", "quantity", "cost_price", "selling_price", "category", "updated_at"],
        "Transactions": [
            "txn_id",
            "timestamp",
            "item_id",
            "item_name",
            "type",
            "quantity",
            "cost_price",
            "selling_price",
            "total_gross",
            "total_cost",
            "total_net",
            "notes",
            "username",
        ],
        "Settings": ["key", "value"],
        "AuditLog": ["timestamp", "username", "event", "status", "message"],
    }

    def __init__(self, workbook_path, reports_dir, backups_dir, default_threshold, store_name):
        self.workbook_path = workbook_path
        self.reports_dir = reports_dir
        self.backups_dir = backups_dir
        self.default_threshold = int(default_threshold)
        self.store_name = store_name
        self._lock = threading.RLock()
        self._ensure_dirs()
        self._initialize_workbook()

    def _ensure_dirs(self):
        os.makedirs(os.path.dirname(self.workbook_path), exist_ok=True)
        os.makedirs(self.reports_dir, exist_ok=True)
        os.makedirs(self.backups_dir, exist_ok=True)

    def _initialize_workbook(self):
        with self._lock:
            if not os.path.exists(self.workbook_path):
                wb = Workbook()
                wb.remove(wb.active)
                for name, headers in self.SHEETS.items():
                    ws = wb.create_sheet(name)
                    ws.append(headers)
                wb.save(self.workbook_path)

            wb = load_workbook(self.workbook_path)
            changed = False
            for name, headers in self.SHEETS.items():
                if name not in wb.sheetnames:
                    ws = wb.create_sheet(name)
                    ws.append(headers)
                    changed = True
                    continue
                ws = wb[name]
                first_row = [cell.value for cell in ws[1]]
                if first_row != headers:
                    ws.delete_rows(1, ws.max_row)
                    ws.append(headers)
                    changed = True
            if changed:
                wb.save(self.workbook_path)

            if self.get_setting("store_name") is None:
                self.set_setting("store_name", self.store_name)
            if self.get_setting("inventory_threshold") is None:
                self.set_setting("inventory_threshold", str(self.default_threshold))

    def _open_wb(self):
        return load_workbook(self.workbook_path)

    @staticmethod
    def _sheet_dict_rows(ws):
        headers = [c.value for c in ws[1]]
        rows = []
        for row in ws.iter_rows(min_row=2, values_only=True):
            if all(v is None or v == "" for v in row):
                continue
            rows.append(dict(zip(headers, row)))
        return rows

    @staticmethod
    def _to_int(value):
        if value is None or value == "":
            return 0
        return int(float(value))

    @staticmethod
    def _to_float(value):
        if value is None or value == "":
            return 0.0
        return float(value)

    def now(self):
        return datetime.now().replace(microsecond=0).isoformat(sep=" ")

    def create_backup(self):
        stamp = datetime.now().strftime("%Y%m%d_%H%M%S")
        backup_path = os.path.join(self.backups_dir, f"store_backup_{stamp}.xlsx")
        shutil.copy2(self.workbook_path, backup_path)
        return backup_path

    def get_setting(self, key):
        with self._lock:
            wb = self._open_wb()
            ws = wb["Settings"]
            for row in ws.iter_rows(min_row=2, values_only=True):
                if row[0] == key:
                    return row[1]
            return None

    def set_setting(self, key, value):
        with self._lock:
            wb = self._open_wb()
            ws = wb["Settings"]
            for idx, row in enumerate(ws.iter_rows(min_row=2, values_only=True), start=2):
                if row[0] == key:
                    ws.cell(row=idx, column=2, value=str(value))
                    wb.save(self.workbook_path)
                    return
            ws.append([key, str(value)])
            wb.save(self.workbook_path)

    def get_threshold(self):
        value = self.get_setting("inventory_threshold")
        return self._to_int(value) if value is not None else self.default_threshold

    def set_threshold(self, threshold):
        self.set_setting("inventory_threshold", str(int(threshold)))

    def list_users(self):
        with self._lock:
            wb = self._open_wb()
            ws = wb["Users"]
            return self._sheet_dict_rows(ws)

    def get_user(self, username):
        username = (username or "").strip().lower()
        users = self.list_users()
        for user in users:
            if str(user["username"]).lower() == username:
                return user
        return None

    def add_user(self, username, password_hash, role="staff", is_active="yes"):
        with self._lock:
            wb = self._open_wb()
            ws = wb["Users"]
            for row in ws.iter_rows(min_row=2, values_only=True):
                if str(row[0]).lower() == username.lower():
                    return False
            ws.append([username, password_hash, role, is_active, self.now(), ""])
            wb.save(self.workbook_path)
            return True

    def update_user_last_login(self, username):
        with self._lock:
            wb = self._open_wb()
            ws = wb["Users"]
            for idx, row in enumerate(ws.iter_rows(min_row=2, values_only=True), start=2):
                if str(row[0]).lower() == username.lower():
                    ws.cell(row=idx, column=6, value=self.now())
                    wb.save(self.workbook_path)
                    return

    def log_audit(self, username, event, status, message=""):
        with self._lock:
            wb = self._open_wb()
            ws = wb["AuditLog"]
            ws.append([self.now(), username, event, status, message])
            wb.save(self.workbook_path)

    def list_inventory(self):
        with self._lock:
            wb = self._open_wb()
            ws = wb["Inventory"]
            rows = self._sheet_dict_rows(ws)
            for row in rows:
                row["quantity"] = self._to_int(row["quantity"])
                row["cost_price"] = self._to_float(row["cost_price"])
                row["selling_price"] = self._to_float(row["selling_price"])
            return sorted(rows, key=lambda item: str(item["item_name"]).lower())

    def _find_inventory_row(self, ws, item_id):
        for idx, row in enumerate(ws.iter_rows(min_row=2, values_only=True), start=2):
            if str(row[0]) == str(item_id):
                return idx, row
        return None, None

    def add_inventory_item(self, item_name, quantity, cost_price, selling_price, category="General"):
        item_id = uuid.uuid4().hex[:8]
        with self._lock:
            wb = self._open_wb()
            ws = wb["Inventory"]
            ws.append(
                [
                    item_id,
                    item_name.strip(),
                    int(quantity),
                    float(cost_price),
                    float(selling_price),
                    category.strip() if category else "General",
                    self.now(),
                ]
            )
            wb.save(self.workbook_path)
        return item_id

    def update_inventory_item(self, item_id, item_name, cost_price, selling_price, category):
        with self._lock:
            wb = self._open_wb()
            ws = wb["Inventory"]
            row_idx, _ = self._find_inventory_row(ws, item_id)
            if row_idx is None:
                return False
            ws.cell(row=row_idx, column=2, value=item_name.strip())
            ws.cell(row=row_idx, column=4, value=float(cost_price))
            ws.cell(row=row_idx, column=5, value=float(selling_price))
            ws.cell(row=row_idx, column=6, value=category.strip() if category else "General")
            ws.cell(row=row_idx, column=7, value=self.now())
            wb.save(self.workbook_path)
            return True

    def adjust_stock(self, item_id, delta_qty, username, notes="", txn_type="ADJUST"):
        delta_qty = int(delta_qty)
        with self._lock:
            wb = self._open_wb()
            inv_ws = wb["Inventory"]
            txn_ws = wb["Transactions"]
            row_idx, row = self._find_inventory_row(inv_ws, item_id)
            if row_idx is None:
                return False, "Item not found."

            item_name = str(row[1])
            current_qty = self._to_int(row[2])
            cost_price = self._to_float(row[3])
            selling_price = self._to_float(row[4])
            new_qty = current_qty + delta_qty
            if new_qty < 0:
                return False, "Stock cannot become negative."

            inv_ws.cell(row=row_idx, column=3, value=new_qty)
            inv_ws.cell(row=row_idx, column=7, value=self.now())

            gross = selling_price * delta_qty if delta_qty > 0 else 0.0
            cost = cost_price * delta_qty if delta_qty > 0 else 0.0
            net = gross - cost
            txn_ws.append(
                [
                    uuid.uuid4().hex[:10],
                    self.now(),
                    item_id,
                    item_name,
                    txn_type,
                    delta_qty,
                    cost_price,
                    selling_price,
                    gross,
                    cost,
                    net,
                    notes,
                    username,
                ]
            )
            wb.save(self.workbook_path)
            return True, "Stock updated successfully."

    def record_sale(self, item_id, quantity, username, notes=""):
        quantity = int(quantity)
        if quantity <= 0:
            return False, "Sale quantity must be greater than zero."

        with self._lock:
            wb = self._open_wb()
            inv_ws = wb["Inventory"]
            txn_ws = wb["Transactions"]
            row_idx, row = self._find_inventory_row(inv_ws, item_id)
            if row_idx is None:
                return False, "Item not found."

            item_name = str(row[1])
            current_qty = self._to_int(row[2])
            cost_price = self._to_float(row[3])
            selling_price = self._to_float(row[4])
            if quantity > current_qty:
                return False, "Cannot sell more than current inventory."

            new_qty = current_qty - quantity
            inv_ws.cell(row=row_idx, column=3, value=new_qty)
            inv_ws.cell(row=row_idx, column=7, value=self.now())

            gross = selling_price * quantity
            cost = cost_price * quantity
            net = gross - cost
            txn_ws.append(
                [
                    uuid.uuid4().hex[:10],
                    self.now(),
                    item_id,
                    item_name,
                    "SALE",
                    quantity,
                    cost_price,
                    selling_price,
                    gross,
                    cost,
                    net,
                    notes,
                    username,
                ]
            )
            wb.save(self.workbook_path)
            return True, "Sale recorded successfully."

    def record_bulk_sale(self, sales_items, username, notes=""):
        if not sales_items:
            return False, "No items to save."

        normalized = []
        requested_by_item = {}
        for line in sales_items:
            item_id = str(line.get("item_id", "")).strip()
            if not item_id:
                continue
            try:
                quantity = int(line.get("quantity", 0))
            except (TypeError, ValueError):
                return False, "All quantities must be whole numbers."
            if quantity <= 0:
                return False, "Each quantity must be greater than zero."
            line_note = str(line.get("notes", "")).strip()
            normalized.append({"item_id": item_id, "quantity": quantity, "notes": line_note})
            requested_by_item[item_id] = requested_by_item.get(item_id, 0) + quantity

        if not normalized:
            return False, "No valid items to save."

        with self._lock:
            wb = self._open_wb()
            inv_ws = wb["Inventory"]
            txn_ws = wb["Transactions"]

            item_cache = {}
            for item_id, total_qty in requested_by_item.items():
                row_idx, row = self._find_inventory_row(inv_ws, item_id)
                if row_idx is None:
                    return False, "One or more items were not found."

                item_name = str(row[1])
                current_qty = self._to_int(row[2])
                cost_price = self._to_float(row[3])
                selling_price = self._to_float(row[4])

                if total_qty > current_qty:
                    return False, f"Not enough stock for {item_name}."

                item_cache[item_id] = {
                    "row_idx": row_idx,
                    "item_name": item_name,
                    "current_qty": current_qty,
                    "cost_price": cost_price,
                    "selling_price": selling_price,
                }

            for item_id, total_qty in requested_by_item.items():
                cache = item_cache[item_id]
                new_qty = cache["current_qty"] - total_qty
                inv_ws.cell(row=cache["row_idx"], column=3, value=new_qty)
                inv_ws.cell(row=cache["row_idx"], column=7, value=self.now())

            batch_id = uuid.uuid4().hex[:10]
            for line in normalized:
                cache = item_cache[line["item_id"]]
                quantity = line["quantity"]
                gross = cache["selling_price"] * quantity
                cost = cache["cost_price"] * quantity
                net = gross - cost
                line_notes = line["notes"]
                if notes:
                    line_notes = f"{notes} | {line_notes}" if line_notes else notes

                txn_ws.append(
                    [
                        batch_id,
                        self.now(),
                        line["item_id"],
                        cache["item_name"],
                        "SALE",
                        quantity,
                        cache["cost_price"],
                        cache["selling_price"],
                        gross,
                        cost,
                        net,
                        line_notes,
                        username,
                    ]
                )

            wb.save(self.workbook_path)
            return True, f"Batch sale saved ({len(normalized)} line item(s))."

    def list_transactions(self):
        with self._lock:
            wb = self._open_wb()
            ws = wb["Transactions"]
            rows = self._sheet_dict_rows(ws)
            for row in rows:
                row["quantity"] = self._to_int(row["quantity"])
                row["total_gross"] = self._to_float(row["total_gross"])
                row["total_cost"] = self._to_float(row["total_cost"])
                row["total_net"] = self._to_float(row["total_net"])
            return rows

    def get_transactions_between(self, start_dt, end_dt):
        result = []
        for row in self.list_transactions():
            stamp = row.get("timestamp")
            if not stamp:
                continue
            try:
                txn_time = datetime.fromisoformat(str(stamp))
            except ValueError:
                continue
            if start_dt <= txn_time <= end_dt and row.get("type") == "SALE":
                result.append(row)
        return result

    def get_revenue_summary(self, start_dt, end_dt):
        txns = self.get_transactions_between(start_dt, end_dt)
        gross = sum(t["total_gross"] for t in txns)
        cost = sum(t["total_cost"] for t in txns)
        net = sum(t["total_net"] for t in txns)
        return {
            "gross": round(gross, 2),
            "cost": round(cost, 2),
            "net": round(net, 2),
            "count": len(txns),
        }

    def get_top_items(self, start_dt, end_dt, limit=5):
        bucket = {}
        for txn in self.get_transactions_between(start_dt, end_dt):
            key = txn.get("item_name", "Unknown")
            bucket[key] = bucket.get(key, 0) + self._to_int(txn.get("quantity"))
        ranked = sorted(bucket.items(), key=lambda item: item[1], reverse=True)
        return ranked[:limit]

    def inventory_report(self):
        threshold = self.get_threshold()
        report_rows = []
        for item in self.list_inventory():
            quantity = self._to_int(item["quantity"])
            cost_price = self._to_float(item["cost_price"])
            selling_price = self._to_float(item["selling_price"])
            report_rows.append(
                {
                    "item_id": item["item_id"],
                    "item_name": item["item_name"],
                    "quantity": quantity,
                    "cost_price": round(cost_price, 2),
                    "selling_price": round(selling_price, 2),
                    "stock_value": round(quantity * cost_price, 2),
                    "potential_revenue": round(quantity * selling_price, 2),
                    "category": item.get("category") or "General",
                    "low_stock": quantity <= threshold,
                }
            )
        return report_rows

    def low_stock_items(self):
        return [item for item in self.inventory_report() if item["low_stock"]]
