document.querySelectorAll('.flash').forEach((el, idx) => {
    const delay = 2600 + idx * 500;
    setTimeout(() => {
        el.style.transition = 'opacity 0.35s ease';
        el.style.opacity = '0';
    }, delay);
    setTimeout(() => el.remove(), delay + 350);
});

(function initBatchSales() {
    const form = document.getElementById('batch-sale-form');
    if (!form) {
        return;
    }

    const linesBody = document.getElementById('sale-lines-body');
    const addLineBtn = document.getElementById('add-line-btn');
    const cartItemCount = document.getElementById('cart-item-count');
    const cartTotalGross = document.getElementById('cart-total-gross');
    const catalogNode = document.getElementById('inventory-item-catalog');
    const itemCatalog = catalogNode ? JSON.parse(catalogNode.textContent) : [];

    const itemById = new Map();
    itemCatalog.forEach((item) => {
        itemById.set(String(item.item_id).toLowerCase(), item);
    });

    function parseNumber(value) {
        const n = Number(value);
        return Number.isFinite(n) ? n : 0;
    }

    function updateRow(row) {
        const itemIdInput = row.querySelector('.item-id-input');
        const qtyInput = row.querySelector('.qty-input');
        const stockDisplay = row.querySelector('.stock-display');
        const priceDisplay = row.querySelector('.price-display');
        const lineTotalDisplay = row.querySelector('.line-total-display');
        const meta = row.querySelector('.lookup-meta');

        const selectedItem = itemById.get(String(itemIdInput.value || '').toLowerCase());
        const stock = parseNumber(selectedItem?.quantity);
        const price = parseNumber(selectedItem?.selling_price);
        const qty = Math.max(0, parseNumber(qtyInput.value));

        stockDisplay.value = selectedItem ? String(stock) : '-';
        priceDisplay.value = price.toFixed(2);
        lineTotalDisplay.value = (price * qty).toFixed(2);
        meta.textContent = selectedItem
            ? `${selectedItem.item_id} - ${selectedItem.item_name}`
            : 'No item selected';
    }

    function searchItems(keyword) {
        const key = String(keyword || '').trim().toLowerCase();
        if (!key) return [];

        const exactId = itemById.get(key);
        if (exactId) return [exactId];

        const exactName = itemCatalog.find((item) => String(item.item_name).toLowerCase() === key);
        if (exactName) return [exactName];

        const startsWith = itemCatalog.filter((item) => {
            const name = String(item.item_name).toLowerCase();
            const itemId = String(item.item_id).toLowerCase();
            return name.startsWith(key) || itemId.startsWith(key);
        });
        if (startsWith.length > 0) return startsWith;

        return itemCatalog.filter((item) => {
            const name = String(item.item_name).toLowerCase();
            const itemId = String(item.item_id).toLowerCase();
            return name.includes(key) || itemId.includes(key);
        });
    }

    function resolveLookupSelection(row, lookupValue) {
        const matches = searchItems(lookupValue);
        const itemIdInput = row.querySelector('.item-id-input');
        const lookupInput = row.querySelector('.item-lookup');

        if (matches.length === 0) {
            itemIdInput.value = '';
            updateRow(row);
            return { ok: false, message: 'No matching item found.' };
        }

        if (matches.length > 1) {
            itemIdInput.value = '';
            updateRow(row);
            return { ok: false, message: 'Multiple matches. Type more letters or item number.' };
        }

        const selected = matches[0];
        itemIdInput.value = selected.item_id;
        lookupInput.value = selected.item_name;
        updateRow(row);
        return { ok: true, message: '' };
    }

    function updateCartTotals() {
        let lines = 0;
        let gross = 0;

        linesBody.querySelectorAll('.sale-line-row').forEach((row) => {
            const itemIdInput = row.querySelector('.item-id-input');
            const qtyInput = row.querySelector('.qty-input');
            const selectedItem = itemById.get(String(itemIdInput.value || '').toLowerCase());
            if (!selectedItem) {
                return;
            }

            const qty = Math.max(0, parseNumber(qtyInput.value));
            const price = parseNumber(selectedItem.selling_price);
            if (qty > 0) {
                lines += 1;
                gross += qty * price;
            }
        });

        cartItemCount.textContent = String(lines);
        cartTotalGross.textContent = gross.toFixed(2);
    }

    function bindRow(row) {
        const lookupInput = row.querySelector('.item-lookup');
        const qtyInput = row.querySelector('.qty-input');

        lookupInput.addEventListener('change', () => {
            const result = resolveLookupSelection(row, lookupInput.value);
            if (!result.ok && lookupInput.value.trim()) {
                const meta = row.querySelector('.lookup-meta');
                meta.textContent = result.message;
            }
            updateRow(row);
            updateCartTotals();
        });

        lookupInput.addEventListener('keydown', (event) => {
            if (event.key !== 'Enter') {
                return;
            }
            event.preventDefault();
            const result = resolveLookupSelection(row, lookupInput.value);
            if (result.ok) {
                qtyInput.focus();
                qtyInput.select();
            } else {
                const meta = row.querySelector('.lookup-meta');
                meta.textContent = result.message;
            }
            updateCartTotals();
        });

        qtyInput.addEventListener('input', () => {
            updateRow(row);
            updateCartTotals();
        });

        row.querySelector('.remove-line-btn').addEventListener('click', () => {
            const rows = linesBody.querySelectorAll('.sale-line-row');
            if (rows.length === 1) {
                row.querySelector('.item-lookup').value = '';
                row.querySelector('.item-id-input').value = '';
                qtyInput.value = '1';
                row.querySelector('input[name="line_notes"]').value = '';
                updateRow(row);
                updateCartTotals();
                return;
            }
            row.remove();
            updateCartTotals();
        });

        updateRow(row);
    }

    function addLine() {
        const source = linesBody.querySelector('.sale-line-row');
        const clone = source.cloneNode(true);
        clone.querySelector('.item-lookup').value = '';
        clone.querySelector('.item-id-input').value = '';
        clone.querySelector('.qty-input').value = '1';
        clone.querySelector('.stock-display').value = '-';
        clone.querySelector('.price-display').value = '0.00';
        clone.querySelector('.line-total-display').value = '0.00';
        clone.querySelector('.lookup-meta').textContent = 'No item selected';
        clone.querySelector('input[name="line_notes"]').value = '';
        linesBody.appendChild(clone);
        bindRow(clone);
        updateCartTotals();
    }

    linesBody.querySelectorAll('.sale-line-row').forEach(bindRow);
    addLineBtn.addEventListener('click', addLine);
    updateCartTotals();
})();
