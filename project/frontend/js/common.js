(function (global) {
  function escapeHtml(str) {
    return String(str === null || str === undefined ? '' : str)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function resolveProductImage(url) {
    const raw = String(url || '').trim();
    if (!raw) return '';
    if (/^(https?:|data:|\/|\.\.\/)/i.test(raw)) return raw;
    if (window.location.pathname.indexOf('/pages/') !== -1 || window.location.href.indexOf('/pages/') !== -1) {
      return '../' + raw;
    }
    return raw;
  }

  function buildFallbackProductSvg(name) {
    const lower = String(name || '').toLowerCase();
    let icon = '<rect x="18" y="14" width="28" height="20" rx="2" stroke="#2c3e50" stroke-width="2" fill="#eaf2f8"/><line x1="14" y1="38" x2="50" y2="38" stroke="#2c3e50" stroke-width="2.5"/>';
    if (lower.includes('headphone') || lower.includes('audio')) {
      icon = '<path d="M16 32v-4a16 16 0 0 1 32 0v4" stroke="#2c3e50" stroke-width="3" fill="none"/><rect x="12" y="28" width="8" height="14" rx="2" fill="#27ae60"/><rect x="44" y="28" width="8" height="14" rx="2" fill="#27ae60"/>';
    } else if (lower.includes('mouse')) {
      icon = '<rect x="22" y="12" width="20" height="32" rx="10" stroke="#2c3e50" stroke-width="2.5" fill="#eaf2f8"/><line x1="32" y1="12" x2="32" y2="24" stroke="#2c3e50" stroke-width="2"/><circle cx="32" cy="20" r="2" fill="#8e44ad"/>';
    } else if (lower.includes('keyboard')) {
      icon = '<rect x="8" y="18" width="48" height="22" rx="2" stroke="#2c3e50" stroke-width="2" fill="#ffffff"/><rect x="12" y="22" width="6" height="4" fill="#2c3e50"/><rect x="20" y="22" width="6" height="4" fill="#2c3e50"/><rect x="28" y="22" width="6" height="4" fill="#2c3e50"/><rect x="36" y="22" width="6" height="4" fill="#2c3e50"/><rect x="44" y="22" width="8" height="4" fill="#e67e22"/><rect x="18" y="30" width="28" height="5" fill="#2980b9"/>';
    } else if (lower.includes('power bank') || lower.includes('mah')) {
      icon = '<rect x="20" y="12" width="24" height="36" rx="3" stroke="#2c3e50" stroke-width="2" fill="#eaf2f8"/><polygon points="34,20 27,31 32,31 30,40 37,29 32,29" fill="#16a085"/>';
    } else if (lower.includes('dock') || lower.includes('usb')) {
      icon = '<rect x="10" y="22" width="44" height="16" rx="2" stroke="#2c3e50" stroke-width="2" fill="#2c3e50"/><rect x="16" y="27" width="8" height="5" fill="#27ae60"/><rect x="28" y="27" width="8" height="5" fill="#2980b9"/><rect x="40" y="27" width="8" height="5" fill="#e67e22"/>';
    }
    return 'data:image/svg+xml;charset=UTF-8,' + encodeURIComponent('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 64 56" width="96" height="84">' + icon + '</svg>');
  }

  function getProductDescription(p) {
    if (p && p.description && p.description.trim()) return p.description.trim();
    const lower = String((p && p.name) || '').toLowerCase();
    if (lower.includes('headphone')) return 'Wireless Bluetooth over-ear audio headset with cushioned earcups and long battery life.';
    if (lower.includes('gaming mouse') || lower.includes('rgb')) return 'High-DPI wireless gaming mouse with customizable RGB lighting and ergonomic grip.';
    if (lower.includes('mouse')) return 'Precision optical wireless mouse designed for responsive everyday and office computing.';
    if (lower.includes('dock')) return 'Multi-port USB docking hub supporting high-speed data transfer, display output, and charging.';
    if (lower.includes('keyboard')) return 'Tactile mechanical keyboard engineered for fast typing accuracy and durable switch lifespan.';
    if (lower.includes('power bank') || lower.includes('mah')) return 'High-capacity 20000mAh portable fast-charging power bank with multi-device USB output.';
    return 'Genuine electronics hardware stocked and quality-verified at our regional warehouse hub.';
  }

  // Collapse duplicate products (same name across multiple warehouses) into one customer card
  function groupProductsByName(products, warehouseMap) {
    const groups = new Map();

    (products || []).forEach(function (p) {
      const key = String(p.name || '').trim().toLowerCase();
      if (!key) return;
      if (!groups.has(key)) {
        groups.set(key, {
          id: p.id,
          name: p.name,
          category: p.category,
          price: p.price,
          imageUrl: p.imageUrl || '',
          description: p.description || '',
          warehouseStocks: {},
          totalStock: 0
        });
      }
      const g = groups.get(key);
      if ((!g.imageUrl || !g.imageUrl.trim()) && p.imageUrl && p.imageUrl.trim()) {
        g.imageUrl = p.imageUrl;
      }
      if ((!g.description || !g.description.trim()) && p.description && p.description.trim()) {
        g.description = p.description;
      }
      const qty = Number(p.stockQty || 0);
      if (qty > 0 && (!g._hasPositive || qty > g._bestQty)) {
        g.id = p.id;
        g._hasPositive = true;
        g._bestQty = qty;
      }
      const whId = String(p.warehouseId);
      g.warehouseStocks[whId] = (g.warehouseStocks[whId] || 0) + qty;
      g.totalStock += qty;
    });

    const result = [];
    groups.forEach(function (g) {
      const whIds = Object.keys(g.warehouseStocks);
      const maxPerWh = whIds.reduce(function (m, id) {
        return Math.max(m, g.warehouseStocks[id]);
      }, 0);
      const whLabels = whIds.map(function (id) {
        const w = warehouseMap && warehouseMap[id];
        return w ? (w.name + ' (' + w.location + ')') : ('Warehouse ' + id);
      });

      result.push({
        id: g.id,
        name: g.name,
        category: g.category,
        price: g.price,
        imageUrl: g.imageUrl,
        description: g.description,
        stockQty: g.totalStock,
        maxSingleStock: maxPerWh,
        warehouseCount: whIds.length,
        warehouseLabel: whIds.length > 1
          ? ('Available in ' + whIds.length + ' Warehouses')
          : (whLabels[0] || 'Warehouse 1')
      });
    });

    return result;
  }

  function syncTabUrl(tabName) {
    try {
      const url = new URL(window.location.href);
      url.searchParams.set('tab', tabName);
      window.history.replaceState(null, '', url.pathname + url.search + url.hash);
    } catch (e) {}
  }

  function restoreInitialTab(defaultTab, showTabFn) {
    const params = new URLSearchParams(window.location.search);
    const requested = params.get('tab') || defaultTab;
    const buttons = document.querySelectorAll('.tab-btn');
    let matchBtn = null;
    buttons.forEach(function (b) {
      const handler = b.getAttribute('onclick') || '';
      if (handler.indexOf("'" + requested + "'") !== -1) {
        matchBtn = b;
      }
    });
    const targetTab = matchBtn ? requested : defaultTab;
    if (!matchBtn) {
      buttons.forEach(function (b) {
        const handler = b.getAttribute('onclick') || '';
        if (!matchBtn && handler.indexOf("'" + targetTab + "'") !== -1) {
          matchBtn = b;
        }
      });
    }
    if (matchBtn && typeof showTabFn === 'function') {
      showTabFn(targetTab, matchBtn);
      return true;
    }
    return false;
  }

  function logoutUser(apiBase, token, redirectUrl) {
    fetch(apiBase + '/logout', { method: 'POST', headers: { Authorization: token } }).catch(function () {});
    localStorage.clear();
    window.location.href = redirectUrl || 'login.html';
  }

  global.AppUtils = {
    escapeHtml: escapeHtml,
    resolveProductImage: resolveProductImage,
    buildFallbackProductSvg: buildFallbackProductSvg,
    getProductDescription: getProductDescription,
    groupProductsByName: groupProductsByName,
    syncTabUrl: syncTabUrl,
    restoreInitialTab: restoreInitialTab,
    logoutUser: logoutUser
  };
})(window);
