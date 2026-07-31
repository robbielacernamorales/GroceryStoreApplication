import os
from datetime import datetime, time, timedelta

from openpyxl import Workbook


def period_bounds(period):
    now = datetime.now()
    if period == "daily":
        start = datetime.combine(now.date(), time.min)
        end = datetime.combine(now.date(), time.max)
        label = now.strftime("%Y-%m-%d")
        return start, end, label

    if period == "weekly":
        start_date = now.date() - timedelta(days=now.weekday())
        end_date = start_date + timedelta(days=6)
        start = datetime.combine(start_date, time.min)
        end = datetime.combine(end_date, time.max)
        label = f"{start_date.isoformat()}_to_{end_date.isoformat()}"
        return start, end, label

    start = datetime(now.year, now.month, 1)
    if now.month == 12:
        next_month = datetime(now.year + 1, 1, 1)
    else:
        next_month = datetime(now.year, now.month + 1, 1)
    end = next_month - timedelta(microseconds=1)
    label = now.strftime("%Y-%m")
    return start, end, label


def export_revenue_report(store, period, reports_dir):
    start, end, label = period_bounds(period)
    summary = store.get_revenue_summary(start, end)
    top_items = store.get_top_items(start, end)
    txns = store.get_transactions_between(start, end)

    wb = Workbook()
    ws_summary = wb.active
    ws_summary.title = "Summary"
    ws_summary.append(["Period", period.title()])
    ws_summary.append(["Range", f"{start} to {end}"])
    ws_summary.append(["Gross Revenue", summary["gross"]])
    ws_summary.append(["COGS", summary["cost"]])
    ws_summary.append(["Net Revenue", summary["net"]])
    ws_summary.append(["Transactions", summary["count"]])

    ws_top = wb.create_sheet("Top Items")
    ws_top.append(["Item Name", "Units Sold"])
    for item_name, qty in top_items:
        ws_top.append([item_name, qty])

    ws_txn = wb.create_sheet("Sales Transactions")
    ws_txn.append(
        [
            "Txn ID",
            "Timestamp",
            "Item ID",
            "Item Name",
            "Quantity",
            "Cost Price",
            "Selling Price",
            "Gross",
            "Cost",
            "Net",
            "User",
            "Notes",
        ]
    )
    for txn in txns:
        ws_txn.append(
            [
                txn.get("txn_id"),
                txn.get("timestamp"),
                txn.get("item_id"),
                txn.get("item_name"),
                txn.get("quantity"),
                txn.get("cost_price"),
                txn.get("selling_price"),
                txn.get("total_gross"),
                txn.get("total_cost"),
                txn.get("total_net"),
                txn.get("username"),
                txn.get("notes"),
            ]
        )

    stamp = datetime.now().strftime("%Y%m%d_%H%M%S")
    filename = f"revenue_{period}_{label}_{stamp}.xlsx"
    file_path = os.path.join(reports_dir, filename)
    wb.save(file_path)
    return file_path


def export_inventory_report(store, reports_dir):
    rows = store.inventory_report()
    wb = Workbook()
    ws = wb.active
    ws.title = "Inventory"
    ws.append(
        [
            "Item ID",
            "Item Name",
            "Category",
            "Quantity",
            "Cost Price",
            "Selling Price",
            "Stock Value",
            "Potential Revenue",
            "Low Stock",
        ]
    )
    for row in rows:
        ws.append(
            [
                row["item_id"],
                row["item_name"],
                row["category"],
                row["quantity"],
                row["cost_price"],
                row["selling_price"],
                row["stock_value"],
                row["potential_revenue"],
                "Yes" if row["low_stock"] else "No",
            ]
        )

    stamp = datetime.now().strftime("%Y%m%d_%H%M%S")
    filename = f"inventory_report_{stamp}.xlsx"
    file_path = os.path.join(reports_dir, filename)
    wb.save(file_path)
    return file_path
