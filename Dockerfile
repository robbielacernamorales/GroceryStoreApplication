FROM python:3.12-slim

ENV PYTHONDONTWRITEBYTECODE=1
ENV PYTHONUNBUFFERED=1

WORKDIR /app

COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

COPY . .

RUN mkdir -p /opt/groceryapp/data /opt/groceryapp/reports /opt/groceryapp/backups

ENV GROCERY_BASE_DIR=/opt/groceryapp
ENV GROCERY_DATA_DIR=/opt/groceryapp/data
ENV GROCERY_REPORTS_DIR=/opt/groceryapp/reports
ENV GROCERY_BACKUPS_DIR=/opt/groceryapp/backups
ENV GROCERY_WORKBOOK_NAME=store_data.xlsx
ENV GROCERY_HOST=0.0.0.0
ENV GROCERY_PORT=8000
ENV GROCERY_DEBUG=0

EXPOSE 8000

CMD ["gunicorn", "--workers", "1", "--threads", "4", "--bind", "0.0.0.0:8000", "wsgi:app"]
