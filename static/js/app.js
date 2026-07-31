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

    function parseNumber(value) {
        const n = Number(value);
        return Number.isFinite(n) ? n : 0;
    }

    function updateRow(row) {
        const itemSelect = row.querySelector('.item-select');
        const qtyInput = row.querySelector('.qty-input');
        const stockDisplay = row.querySelector('.stock-display');
        const priceDisplay = row.querySelector('.price-display');
        const lineTotalDisplay = row.querySelector('.line-total-display');

        const selected = itemSelect.options[itemSelect.selectedIndex];
        const stock = parseNumber(selected?.dataset.stock);
        const price = parseNumber(selected?.dataset.price);
        const qty = Math.max(0, parseNumber(qtyInput.value));

        stockDisplay.value = selected?.value ? String(stock) : '-';
        priceDisplay.value = price.toFixed(2);
        lineTotalDisplay.value = (price * qty).toFixed(2);
    }

    function updateCartTotals() {
        let lines = 0;
        let gross = 0;

        linesBody.querySelectorAll('.sale-line-row').forEach((row) => {
            const itemSelect = row.querySelector('.item-select');
            const qtyInput = row.querySelector('.qty-input');
            const selected = itemSelect.options[itemSelect.selectedIndex];
            if (!selected?.value) {
                return;
            }

            const qty = Math.max(0, parseNumber(qtyInput.value));
            const price = parseNumber(selected.dataset.price);
            if (qty > 0) {
                lines += 1;
                gross += qty * price;
            }
        });

        cartItemCount.textContent = String(lines);
        cartTotalGross.textContent = gross.toFixed(2);
    }

    function bindRow(row) {
        row.querySelector('.item-select').addEventListener('change', () => {
            updateRow(row);
            updateCartTotals();
        });
        row.querySelector('.qty-input').addEventListener('input', () => {
            updateRow(row);
            updateCartTotals();
        });
        row.querySelector('.remove-line-btn').addEventListener('click', () => {
            const rows = linesBody.querySelectorAll('.sale-line-row');
            if (rows.length === 1) {
                row.querySelector('.item-select').value = '';
                row.querySelector('.qty-input').value = '1';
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
        clone.querySelector('.item-select').value = '';
        clone.querySelector('.qty-input').value = '1';
        clone.querySelector('.stock-display').value = '-';
        clone.querySelector('.price-display').value = '0.00';
        clone.querySelector('.line-total-display').value = '0.00';
        clone.querySelector('input[name="line_notes"]').value = '';
        linesBody.appendChild(clone);
        bindRow(clone);
        updateCartTotals();
    }

    linesBody.querySelectorAll('.sale-line-row').forEach(bindRow);
    addLineBtn.addEventListener('click', addLine);
    updateCartTotals();
})();
