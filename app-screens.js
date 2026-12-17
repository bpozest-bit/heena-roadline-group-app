/* Heena Roadline Group — UI Screens, Modals & PWA Interactions */
(function (global) {
  'use strict';

  const C = global.HRCore;
  const esc = C.escapeHtml;

  const UI = {
    state: null,
    activeTab: 'home', // home | bookings | parties | billing | fleet | more
    companyFilter: 'ALL',
    bookingStatusFilter: 'ALL',
    bookingSearch: '',
    partySearch: '',
    vehicleSearch: '',
    fleetTab: 'vehicles', // vehicles | categories | drivers
    reportPeriod: 'DAILY', // DAILY | MONTHLY | ANNUAL
    syncStatus: navigator.onLine ? 'saved' : 'offline',
    deferredPrompt: null,
    isStandalone: false,
    adminPreviewDriverId: '',
    authMode: 'ADMIN', // ADMIN | DRIVER
    toastTimer: null
  };

  function isStandaloneMode() {
    return (
      global.matchMedia('(display-mode: standalone)').matches ||
      global.navigator.standalone === true
    );
  }

  function companyShort(cid) {
    const cfg = UI.state.companyConfigs[cid] || C.COMPANY_DEFAULTS[cid];
    return cfg ? cfg.shortLabel || cfg.displayName : cid;
  }

  function companyBadge(cid) {
    return `<span class="company-badge company-${esc(cid)}">${esc(companyShort(cid))}</span>`;
  }

  function statusLabel(st) {
    const L = UI.state.language;
    if (st === 'STARTED') return C.t(L, 'started');
    if (st === 'COMPLETED') return C.t(L, 'completed');
    return C.t(L, 'pending');
  }

  function nextStatus(st) {
    if (st === 'PENDING') return 'STARTED';
    if (st === 'STARTED') return 'COMPLETED';
    return 'PENDING';
  }

  function toast(msg) {
    const el = document.getElementById('snackbar');
    if (!el) return;
    el.textContent = msg;
    el.classList.remove('hidden');
    if (UI.toastTimer) clearTimeout(UI.toastTimer);
    UI.toastTimer = setTimeout(() => el.classList.add('hidden'), 2800);
  }

  function commit(reRender = true) {
    C.scheduleSave(UI.state, status => {
      UI.syncStatus = status;
      const pill = document.getElementById('syncPill');
      if (pill) {
        pill.className = `sync-pill ${status}`;
        pill.textContent =
          status === 'syncing'
            ? C.t(UI.state.language, 'syncing')
            : status === 'offline'
            ? C.t(UI.state.language, 'offlineQueue')
            : C.t(UI.state.language, 'saved');
      }
    });
    if (reRender) render();
  }

  function applyTheme() {
    document.documentElement.classList.toggle('dark', !!UI.state.darkMode);
  }

  function closeModal() {
    const root = document.getElementById('modalRoot');
    if (root) root.innerHTML = '';
  }

  function openModal(title, bodyHtml, footerHtml, onMount) {
    const root = document.getElementById('modalRoot');
    if (!root) return;
    root.innerHTML = `
      <div class="modal-backdrop" id="modalBackdrop">
        <div class="modal-card" role="dialog" aria-modal="true">
          <div class="modal-header">
            <div class="bold" style="font-size:16px">${esc(title)}</div>
            <button class="icon-btn" id="modalCloseBtn" aria-label="Close">${C.icon('close')}</button>
          </div>
          <div class="modal-body" id="modalBody">${bodyHtml}</div>
          ${footerHtml ? `<div class="modal-footer" id="modalFooter">${footerHtml}</div>` : ''}
        </div>
      </div>
    `;
    document.getElementById('modalCloseBtn').onclick = closeModal;
    document.getElementById('modalBackdrop').onclick = e => {
      if (e.target.id === 'modalBackdrop') closeModal();
    };
    if (onMount) onMount(root);
  }

  async function triggerInstall() {
    if (UI.deferredPrompt) {
      UI.deferredPrompt.prompt();
      const choice = await UI.deferredPrompt.userChoice;
      if (choice && choice.outcome === 'accepted') {
        toast('Installing Heena Roadline Group...');
        UI.deferredPrompt = null;
      }
      render();
      return;
    }
    openModal(
      'Install Heena Roadline PWA',
      `<div class="stack-sm">
        <p style="margin:0">Install this app on your phone or computer for one-tap access and full offline mode:</p>
        <div class="card">
          <div class="bold">Android (Chrome / Edge)</div>
          <div class="muted">Tap the browser menu <strong>⋮</strong> (top right) and select <strong>Install app</strong> or <strong>Add to Home screen</strong>.</div>
        </div>
        <div class="card">
          <div class="bold">iPhone / iPad (Safari)</div>
          <div class="muted">Tap the <strong>Share</strong> icon and choose <strong>Add to Home Screen</strong>.</div>
        </div>
        <div class="card">
          <div class="bold">Desktop (Chrome / Edge)</div>
          <div class="muted">Click the install icon in the right side of the address bar.</div>
        </div>
      </div>`,
      `<button class="btn btn-primary" id="okInstBtn">Got it</button>`,
      r => {
        r.querySelector('#okInstBtn').onclick = closeModal;
      }
    );
  }

  function renderInstallBtn() {
    if (UI.isStandalone) return '';
    return `<button class="btn btn-install" id="installPwaBtn" title="Install App">${C.icon('install')}<span>${esc(C.t(UI.state.language, 'installApp'))}</span></button>`;
  }

  function renderCompanyChips(selected, attrName = 'data-comp') {
    const L = UI.state.language;
    return `
      <div class="scroll-x">
        <button class="chip ${selected === 'ALL' ? 'selected' : ''}" ${attrName}="ALL">${esc(C.t(L, 'allCompanies'))}</button>
        ${C.COMPANY_IDS.map(
          cid => `<button class="chip ${selected === cid ? 'selected' : ''}" ${attrName}="${cid}">${esc(companyShort(cid))}</button>`
        ).join('')}
      </div>
    `;
  }

  // ==================== AUTH SCREEN ====================
  function renderAuthScreen() {
    const L = UI.state.language;
    return `
      <div class="auth-screen">
        <div class="auth-box">
          <img src="./assets/brand_logo_hr.png" alt="Heena Roadline Group" class="auth-logo" />
          <div style="text-align:center">
            <h1 style="margin:0;font-size:22px">${esc(C.t(L, 'appTitle'))}</h1>
            <div class="muted">${esc(C.t(L, 'ownerSubtitle'))}</div>
          </div>

          <div class="row-wrap" style="justify-content:center">
            ${['EN', 'HI', 'GU']
              .map(
                code => `<button class="chip ${L === code ? 'selected' : ''}" data-lang="${code}">${code === 'EN' ? 'English' : code === 'HI' ? 'हिंदी' : 'ગુજરાતી'}</button>`
              )
              .join('')}
            ${renderInstallBtn()}
          </div>

          <div class="tabs" style="grid-template-columns:1fr 1fr">
            <button class="tab-btn ${UI.authMode === 'ADMIN' ? 'active' : ''}" data-auth-tab="ADMIN">${esc(C.t(L, 'adminMode'))}</button>
            <button class="tab-btn ${UI.authMode === 'DRIVER' ? 'active' : ''}" data-auth-tab="DRIVER">${esc(C.t(L, 'driverMode'))}</button>
          </div>

          ${
            UI.authMode === 'ADMIN'
              ? `<form class="card stack" id="adminLoginForm">
                  <div class="bold" style="font-size:16px">Mahendra Patel — Admin</div>
                  <div class="field">
                    <label class="field-label" for="adminPinInput">${esc(C.t(L, 'enterAdminPin'))}</label>
                    <input class="input" id="adminPinInput" type="password" inputmode="numeric" maxlength="6" placeholder="••••" autocomplete="off" required />
                  </div>
                  <div class="muted small">${esc(C.t(L, 'defaultPinHint'))}</div>
                  <div id="authErr" class="small" style="color:var(--error);font-weight:700"></div>
                  <button type="submit" class="btn btn-primary">${esc(C.t(L, 'unlockAdmin'))}</button>
                </form>`
              : `<form class="card stack" id="driverLoginForm">
                  <div class="bold" style="font-size:16px">${esc(C.t(L, 'driverMode'))}</div>
                  <div class="field">
                    <label class="field-label" for="drvIdentifier">${esc(C.t(L, 'driverPhoneOrEmail'))}</label>
                    <input class="input" id="drvIdentifier" type="text" placeholder="e.g. 9825012345 or driver@gmail.com" required />
                  </div>
                  <div class="field">
                    <label class="field-label" for="drvNameOpt">${esc(C.t(L, 'driverNameOpt'))}</label>
                    <input class="input" id="drvNameOpt" type="text" placeholder="Rameshbhai" />
                  </div>
                  <div id="authErr" class="small" style="color:var(--error);font-weight:700"></div>
                  <button type="submit" class="btn btn-primary">${esc(C.t(L, 'signInDriver'))}</button>
                </form>`
          }
        </div>
      </div>
    `;
  }

  function bindAuthEvents(root) {
    root.querySelectorAll('[data-lang]').forEach(btn => {
      btn.onclick = () => {
        UI.state.language = btn.getAttribute('data-lang');
        commit();
      };
    });
    const inst = root.querySelector('#installPwaBtn');
    if (inst) inst.onclick = triggerInstall;

    root.querySelectorAll('[data-auth-tab]').forEach(btn => {
      btn.onclick = () => {
        UI.authMode = btn.getAttribute('data-auth-tab');
        render();
      };
    });

    const adminForm = root.querySelector('#adminLoginForm');
    if (adminForm) {
      adminForm.onsubmit = async e => {
        e.preventDefault();
        const pin = root.querySelector('#adminPinInput').value.trim();
        const err = root.querySelector('#authErr');
        const res = await C.verifyAdminPin(UI.state, pin);
        await C.saveState(UI.state);
        if (!res.ok) {
          err.textContent = res.locked
            ? `${C.t(UI.state.language, 'pinLocked')} (${res.remainingSec}s)`
            : `${C.t(UI.state.language, 'invalidPin')} (${res.attemptsLeft} left)`;
          return;
        }
        UI.state.auth = { role: 'ADMIN', driverPhone: '', driverEmail: '', driverName: '' };
        UI.adminPreviewDriverId = '';
        commit();
      };
    }

    const drvForm = root.querySelector('#driverLoginForm');
    if (drvForm) {
      drvForm.onsubmit = e => {
        e.preventDefault();
        const idVal = root.querySelector('#drvIdentifier').value.trim();
        const nameVal = root.querySelector('#drvNameOpt').value.trim();
        if (!idVal) return;
        const isEmail = idVal.includes('@');
        UI.state.auth = {
          role: 'DRIVER',
          driverPhone: isEmail ? '' : idVal,
          driverEmail: isEmail ? idVal : '',
          driverName: nameVal
        };
        commit();
      };
    }
  }

  // ==================== TOP BAR & NAV SHELL ====================
  function renderTopBar(isDriverView) {
    const L = UI.state.language;
    const syncText =
      UI.syncStatus === 'syncing'
        ? C.t(L, 'syncing')
        : UI.syncStatus === 'offline'
        ? C.t(L, 'offlineQueue')
        : C.t(L, 'saved');
    return `
      <header class="top-app-bar">
        <div class="brand-title-wrap">
          <img src="./assets/brand_logo_hr.png" alt="Logo" class="brand-mini-logo" />
          <div style="min-width:0">
            <div class="top-bar-title">${esc(isDriverView ? C.t(L, 'driverViewTitle') : C.t(L, 'appTitle'))}</div>
            <div class="top-bar-subtitle">${esc(isDriverView ? C.t(L, 'driverViewSub') : C.t(L, 'ownerSubtitle'))}</div>
          </div>
        </div>
        <div class="top-bar-actions">
          ${renderInstallBtn()}
          <span class="sync-pill ${UI.syncStatus}" id="syncPill">${esc(syncText)}</span>
          <button class="btn btn-outline btn-sm" id="cycleLangBtn" title="Language">${esc(L)}</button>
          <button class="icon-btn" id="toggleThemeBtn" aria-label="Toggle Theme">${C.icon('sun')}</button>
          ${
            UI.adminPreviewDriverId
              ? `<button class="btn btn-tonal btn-sm" id="exitPreviewBtn">Admin</button>`
              : `<button class="icon-btn" id="signOutBtn" aria-label="Sign Out" title="${esc(C.t(L, 'signOut'))}">${C.icon('logout')}</button>`
          }
        </div>
      </header>
    `;
  }

  function bindTopBarEvents(root) {
    const inst = root.querySelector('#installPwaBtn');
    if (inst) inst.onclick = triggerInstall;

    const langBtn = root.querySelector('#cycleLangBtn');
    if (langBtn) {
      langBtn.onclick = () => {
        const order = ['EN', 'HI', 'GU'];
        const idx = (order.indexOf(UI.state.language) + 1) % order.length;
        UI.state.language = order[idx];
        commit();
      };
    }

    const themeBtn = root.querySelector('#toggleThemeBtn');
    if (themeBtn) {
      themeBtn.onclick = () => {
        UI.state.darkMode = !UI.state.darkMode;
        applyTheme();
        commit();
      };
    }

    const exitPreview = root.querySelector('#exitPreviewBtn');
    if (exitPreview) {
      exitPreview.onclick = () => {
        UI.adminPreviewDriverId = '';
        render();
      };
    }

    const signOut = root.querySelector('#signOutBtn');
    if (signOut) {
      signOut.onclick = () => {
        UI.state.auth = { role: null, driverPhone: '', driverEmail: '', driverName: '' };
        UI.adminPreviewDriverId = '';
        commit();
      };
    }
  }

  // ==================== DASHBOARD SCREEN ====================
  function renderDashboard() {
    const L = UI.state.language;
    const today = C.todayIsoDate();
    const filt = UI.companyFilter;
    const matchComp = b => filt === 'ALL' || b.companyId === filt;

    const todayBookings = UI.state.bookings.filter(b => b.date === today && matchComp(b));
    const todayRev = todayBookings.reduce((s, b) => s + Number(b.totalAmountPaise || 0), 0);
    const ledgers = C.computePartyLedgers(UI.state);
    const totalPending = ledgers.reduce((s, l) => s + l.pendingPaise, 0);
    const vehiclesCount = UI.state.vehicles.filter(v => filt === 'ALL' || v.companyId === filt).length;

    const recent = UI.state.bookings
      .filter(matchComp)
      .slice()
      .sort((a, b) => (b.updatedAt || 0) - (a.updatedAt || 0))
      .slice(0, 6);

    return `
      <div class="stack">
        <div class="hero-card">
          <img src="./assets/hero_logistics.jpg" alt="" class="hero-bg" />
          <div class="hero-overlay"></div>
          <div class="hero-content">
            <div class="small" style="opacity:0.85;letter-spacing:0.6px;font-weight:700">AHMEDABAD • MULTI-COMPANY FLEET</div>
            <div style="font-size:21px;font-weight:800;margin:2px 0">${esc(C.t(L, 'appTitle'))}</div>
            <div class="small" style="opacity:0.9">Heena Roadways • Mamta Patidar • Amar Travel & Tour</div>
          </div>
        </div>

        ${renderCompanyChips(filt, 'data-home-comp')}

        <div class="kpi-grid">
          <div class="kpi-card">
            <div class="kpi-label">${esc(C.t(L, 'todayTrips'))}</div>
            <div class="kpi-value">${todayBookings.length}</div>
          </div>
          <div class="kpi-card">
            <div class="kpi-label">${esc(C.t(L, 'todayRevenue'))}</div>
            <div class="kpi-value" style="color:var(--primary)">${esc(C.formatRupees(todayRev, false))}</div>
          </div>
          <div class="kpi-card">
            <div class="kpi-label">${esc(C.t(L, 'pendingTotal'))}</div>
            <div class="kpi-value" style="color:var(--error)">${esc(C.formatRupees(totalPending, false))}</div>
          </div>
          <div class="kpi-card">
            <div class="kpi-label">${esc(C.t(L, 'activeVehicles'))}</div>
            <div class="kpi-value">${vehiclesCount}</div>
          </div>
        </div>

        <div class="card stack-sm">
          <div class="bold">${esc(C.t(L, 'quickActions'))}</div>
          <div class="grid-2">
            <button class="btn btn-primary" id="qaNewBooking">${C.icon('plus')} ${esc(C.t(L, 'newBooking'))}</button>
            <button class="btn btn-tonal" id="qaCreateBill">${C.icon('billing')} ${esc(C.t(L, 'createBill'))}</button>
            <button class="btn btn-outline" id="qaAddParty">${C.icon('parties')} ${esc(C.t(L, 'addParty'))}</button>
            <button class="btn btn-outline" id="qaPay">${esc(C.t(L, 'recordPayment'))}</button>
          </div>
        </div>

        <div class="row-between">
          <div class="bold" style="font-size:16px">${esc(C.t(L, 'recentBookings'))}</div>
          <button class="btn btn-outline btn-sm" id="seeAllBookingsBtn">View All</button>
        </div>

        ${
          recent.length === 0
            ? `<div class="card muted" style="text-align:center;padding:22px">${esc(C.t(L, 'noBookingsYet'))}</div>`
            : recent.map(b => renderBookingCard(b)).join('')
        }
      </div>
    `;
  }

  function bindDashboardEvents(root) {
    root.querySelectorAll('[data-home-comp]').forEach(btn => {
      btn.onclick = () => {
        UI.companyFilter = btn.getAttribute('data-home-comp');
        render();
      };
    });
    const qaB = root.querySelector('#qaNewBooking');
    if (qaB) qaB.onclick = () => openBookingModal(null);
    const qaBill = root.querySelector('#qaCreateBill');
    if (qaBill) qaBill.onclick = () => openInvoiceModal(null);
    const qaParty = root.querySelector('#qaAddParty');
    if (qaParty) qaParty.onclick = () => openPartyModal(null);
    const qaPay = root.querySelector('#qaPay');
    if (qaPay) qaPay.onclick = () => openPaymentModal(null);
    const seeAll = root.querySelector('#seeAllBookingsBtn');
    if (seeAll) {
      seeAll.onclick = () => {
        UI.activeTab = 'bookings';
        render();
      };
    }
    bindBookingCardActions(root);
  }

  // ==================== BOOKINGS SCREEN ====================
  function renderBookingCard(b) {
    const L = UI.state.language;
    const isTaxi = b.companyId === 'AMAR_TRAVEL';
    const photoCount = (b.attachments || []).length;
    return `
      <div class="card stack-sm" data-booking-id="${esc(b.id)}">
        <div class="row-between">
          <div class="row-wrap">
            ${companyBadge(b.companyId)}
            <span class="muted small">${esc(C.displayDate(b.date))} ${esc(b.time || '')}</span>
          </div>
          <button class="status-badge status-${esc(b.status)}" data-cycle-status="${esc(b.id)}" title="Tap to change status">${esc(statusLabel(b.status))}</button>
        </div>

        <div class="row-between" style="align-items:flex-start">
          <div class="flex-1">
            <div class="bold" style="font-size:15.5px">${esc(b.partyName || 'Walk-in Party')}</div>
            <div class="small muted">${esc(b.pickupLocation)} → ${esc(b.dropLocation)}</div>
          </div>
          <div class="bold" style="font-size:16px;color:var(--primary)">${esc(C.formatRupees(b.totalAmountPaise))}</div>
        </div>

        <div class="row-wrap small muted">
          <button type="button" class="chip" style="min-height:30px;padding:3px 10px;font-size:12px" data-quick-veh="${esc(b.id)}" title="Edit vehicle number">
            🚛 ${esc(b.vehicleNumber || 'Set Vehicle')} (${esc(b.vehicleCategory || '-')}) ✎
          </button>
          ${b.driverName ? `<span>• Driver: <strong>${esc(b.driverName)}</strong></span>` : ''}
          ${
            isTaxi
              ? `<span>• ${b.cabTripType === 'OUTSTATION' ? 'Outstation Cab' : 'Local Cab'}</span>`
              : `<span>• ${esc(b.materialType || 'Material')} • Fera: ${b.feraCount || 1} • ${b.labourIncluded ? `${C.t(L, 'withLabour')} (${b.labourCount || 1})` : C.t(L, 'withoutLabour')}</span>`
          }
          ${b.challanNumber ? `<span>• Challan: ${esc(b.challanNumber)}</span>` : ''}
          ${b.ewayBillNumber ? `<span>• E-Way: ${esc(b.ewayBillNumber)}</span>` : ''}
          ${photoCount > 0 ? `<span>• 📷 ${photoCount} photo(s)</span>` : ''}
        </div>

        <div class="row-wrap">
          ${b.partyPhone ? `<a class="btn btn-outline btn-sm" href="tel:${esc(b.partyPhone)}">${C.icon('phone')} ${esc(C.t(L, 'callParty'))}</a>` : ''}
          <button class="btn btn-outline btn-sm" data-wa-driver="${esc(b.id)}">${C.icon('whatsapp')} ${esc(C.t(L, 'shareDriverWa'))}</button>
          <button class="btn btn-outline btn-sm" data-edit-booking="${esc(b.id)}">${C.icon('edit')} Edit</button>
          <button class="btn btn-outline btn-sm" style="color:var(--error)" data-del-booking="${esc(b.id)}">${C.icon('trash')}</button>
        </div>
      </div>
    `;
  }

  function renderBookingsScreen() {
    const L = UI.state.language;
    const q = UI.bookingSearch.trim().toLowerCase();
    const list = UI.state.bookings
      .filter(b => UI.companyFilter === 'ALL' || b.companyId === UI.companyFilter)
      .filter(b => UI.bookingStatusFilter === 'ALL' || b.status === UI.bookingStatusFilter)
      .filter(b => {
        if (!q) return true;
        return [b.partyName, b.pickupLocation, b.dropLocation, b.vehicleNumber, b.driverName, b.challanNumber]
          .filter(Boolean)
          .some(v => v.toLowerCase().includes(q));
      })
      .slice()
      .sort((a, b) => (b.date || '').localeCompare(a.date || '') || (b.updatedAt || 0) - (a.updatedAt || 0));

    return `
      <div class="stack">
        <input class="input" id="bookingSearchInput" type="search" placeholder="Search party, pickup, drop, vehicle, driver..." value="${esc(UI.bookingSearch)}" />
        ${renderCompanyChips(UI.companyFilter, 'data-bk-comp')}
        <div class="scroll-x">
          ${['ALL', 'PENDING', 'STARTED', 'COMPLETED']
            .map(
              st => `<button class="chip ${UI.bookingStatusFilter === st ? 'selected' : ''}" data-bk-st="${st}">${st === 'ALL' ? 'All Status' : esc(statusLabel(st))}</button>`
            )
            .join('')}
        </div>
        ${
          list.length === 0
            ? `<div class="card muted" style="text-align:center;padding:24px">${esc(C.t(L, 'noBookingsYet'))}</div>`
            : list.map(b => renderBookingCard(b)).join('')
        }
      </div>
      <button class="fab" id="fabNewBooking">${C.icon('plus')} <span>${esc(C.t(L, 'newBooking'))}</span></button>
    `;
  }

  function bindBookingCardActions(root) {
    root.querySelectorAll('[data-cycle-status]').forEach(btn => {
      btn.onclick = () => {
        const id = btn.getAttribute('data-cycle-status');
        const b = UI.state.bookings.find(x => x.id === id);
        if (!b) return;
        b.status = nextStatus(b.status);
        b.updatedAt = Date.now();
        commit();
        toast(`Status updated: ${statusLabel(b.status)}`);
      };
    });
    root.querySelectorAll('[data-wa-driver]').forEach(btn => {
      btn.onclick = () => {
        const b = UI.state.bookings.find(x => x.id === btn.getAttribute('data-wa-driver'));
        if (!b) return;
        const cfg = UI.state.companyConfigs[b.companyId] || C.COMPANY_DEFAULTS[b.companyId];
        C.openWhatsApp(b.driverPhone || '', C.buildDriverWhatsAppMessage(b, cfg));
      };
    });
    root.querySelectorAll('[data-quick-veh]').forEach(btn => {
      btn.onclick = () => {
        const b = UI.state.bookings.find(x => x.id === btn.getAttribute('data-quick-veh'));
        if (b) openQuickBookingVehicleModal(b);
      };
    });
    root.querySelectorAll('[data-edit-booking]').forEach(btn => {
      btn.onclick = () => {
        const b = UI.state.bookings.find(x => x.id === btn.getAttribute('data-edit-booking'));
        if (b) openBookingModal(b);
      };
    });
    root.querySelectorAll('[data-del-booking]').forEach(btn => {
      btn.onclick = () => {
        const id = btn.getAttribute('data-del-booking');
        if (!global.confirm('Delete this booking?')) return;
        UI.state.bookings = UI.state.bookings.filter(x => x.id !== id);
        commit();
        toast('Booking deleted');
      };
    });
  }

  function openQuickBookingVehicleModal(booking) {
    openModal(
      `Edit Vehicle Number — ${booking.partyName || 'Booking'}`,
      `
        <div class="field">
          <label class="field-label">Pick Saved Vehicle</label>
          <select class="select" id="qvSelect">
            <option value="">-- Enter / Edit Manually --</option>
            ${UI.state.vehicles.map(v => `<option value="${esc(v.id)}" ${booking.vehicleNumber === v.number ? 'selected' : ''}>${esc(v.number)} (${esc(v.category)})</option>`).join('')}
          </select>
        </div>
        <div class="field">
          <label class="field-label">Vehicle Number *</label>
          <input class="input" id="qvNum" value="${esc(booking.vehicleNumber)}" placeholder="GJ01XX1234" />
        </div>
        <div class="field">
          <label class="field-label">Vehicle Category</label>
          <select class="select" id="qvCat">
            ${UI.state.categories.map(cat => `<option value="${esc(cat.name)}" ${booking.vehicleCategory === cat.name ? 'selected' : ''}>${esc(cat.name)}</option>`).join('')}
          </select>
        </div>
        <label class="row" style="cursor:pointer">
          <input type="checkbox" id="qvSaveFleet" checked />
          <span class="small bold">Save vehicle number to Fleet if not listed</span>
        </label>
      `,
      `<button class="btn btn-outline" id="qvCancel">Cancel</button>
       <button class="btn btn-primary" id="qvSave">Save Vehicle Number</button>`,
      root => {
        const numInput = root.querySelector('#qvNum');
        numInput.oninput = () => {
          numInput.value = numInput.value.toUpperCase();
        };
        root.querySelector('#qvSelect').onchange = e => {
          const v = UI.state.vehicles.find(x => x.id === e.target.value);
          if (v) {
            numInput.value = v.number;
            root.querySelector('#qvCat').value = v.category;
          }
        };
        root.querySelector('#qvCancel').onclick = closeModal;
        root.querySelector('#qvSave').onclick = () => {
          const newNum = numInput.value.trim().toUpperCase();
          const newCat = root.querySelector('#qvCat').value;
          if (!newNum) {
            toast('Please enter a vehicle number');
            return;
          }
          let matched = UI.state.vehicles.find(v => v.number.toUpperCase() === newNum);
          if (!matched && root.querySelector('#qvSaveFleet').checked) {
            matched = {
              id: C.uid('veh'),
              companyId: booking.companyId || 'HEENA_ROADWAYS',
              number: newNum,
              category: newCat,
              defaultDriverId: booking.driverId || '',
              status: 'ACTIVE',
              notes: ''
            };
            UI.state.vehicles.push(matched);
          }
          booking.vehicleId = matched ? matched.id : '';
          booking.vehicleNumber = newNum;
          booking.vehicleCategory = newCat;
          booking.updatedAt = Date.now();
          closeModal();
          commit();
          toast(`Vehicle updated: ${newNum}`);
        };
      }
    );
  }

  function bindBookingsEvents(root) {
    const search = root.querySelector('#bookingSearchInput');
    if (search) {
      search.oninput = () => {
        UI.bookingSearch = search.value;
        render();
        const next = document.getElementById('bookingSearchInput');
        if (next) {
          next.focus();
          next.setSelectionRange(next.value.length, next.value.length);
        }
      };
    }
    root.querySelectorAll('[data-bk-comp]').forEach(btn => {
      btn.onclick = () => {
        UI.companyFilter = btn.getAttribute('data-bk-comp');
        render();
      };
    });
    root.querySelectorAll('[data-bk-st]').forEach(btn => {
      btn.onclick = () => {
        UI.bookingStatusFilter = btn.getAttribute('data-bk-st');
        render();
      };
    });
    const fab = root.querySelector('#fabNewBooking');
    if (fab) fab.onclick = () => openBookingModal(null);
    bindBookingCardActions(root);
  }

  function openBookingModal(existing) {
    const isNew = !existing;
    const draft = isNew && UI.state.drafts.booking ? UI.state.drafts.booking : null;
    const model = existing
      ? JSON.parse(JSON.stringify(existing))
      : draft
      ? JSON.parse(JSON.stringify(draft))
      : {
          id: C.uid('bk'),
          companyId: UI.companyFilter !== 'ALL' ? UI.companyFilter : 'HEENA_ROADWAYS',
          partyId: '',
          partyName: '',
          partyPhone: '',
          date: C.todayIsoDate(),
          time: C.nowTime(),
          pickupLocation: '',
          dropLocation: '',
          materialType: '',
          cabTripType: 'LOCAL',
          labourIncluded: false,
          labourCount: 1,
          labourChargePaise: 0,
          vehicleCategory: UI.state.categories[0] ? UI.state.categories[0].name : '3-Wheeler',
          vehicleNumber: '',
          driverId: '',
          driverName: '',
          driverPhone: '',
          driverEmail: '',
          feraCount: 1,
          farePaise: 0,
          tollPermitPaise: 0,
          challanNumber: '',
          ewayBillNumber: '',
          applyGst: false,
          gstPercent: 5,
          totalAmountPaise: 0,
          status: 'PENDING',
          notes: '',
          attachments: [],
          billed: false
        };

    function renderAttachmentsHtml() {
      const list = model.attachments || [];
      if (list.length === 0) return `<div class="muted small">No POD, challan, or expense photos attached yet.</div>`;
      return `<div class="thumb-row">
        ${list
          .map(
            (att, idx) => `
          <div class="thumb-card" data-view-att="${idx}">
            <img src="${att.dataUrl}" alt="${esc(att.label)}" class="thumb-img" />
            <div class="row-between" style="padding:4px 6px">
              <span class="small bold">${esc(att.label || 'POD')}</span>
              <button type="button" class="icon-btn" style="min-width:30px;min-height:30px;color:var(--error)" data-del-att="${idx}">${C.icon('trash')}</button>
            </div>
          </div>`
          )
          .join('')}
      </div>`;
    }

    function renderFormBody() {
      const fareSplit = C.splitRsPs(model.farePaise);
      const labSplit = C.splitRsPs(model.labourChargePaise);
      const tollSplit = C.splitRsPs(model.tollPermitPaise);
      const isTaxi = model.companyId === 'AMAR_TRAVEL';
      model.totalAmountPaise = C.bookingTotalPaise(model);

      return `
        ${isNew && draft ? `<div class="row-between small" style="background:var(--primary-container);padding:6px 10px;border-radius:8px"><span>Draft auto-restored</span><button type="button" class="btn btn-sm btn-outline" id="clearBkDraft">Clear Draft</button></div>` : ''}
        <div class="field">
          <label class="field-label">Company</label>
          <select class="select" id="bkCompany">
            ${C.COMPANY_IDS.map(cid => `<option value="${cid}" ${model.companyId === cid ? 'selected' : ''}>${esc(companyShort(cid))}</option>`).join('')}
          </select>
        </div>

        <div class="grid-2">
          <div class="field">
            <label class="field-label">Select Saved Party</label>
            <select class="select" id="bkPartySelect">
              <option value="">-- Custom / New Party --</option>
              ${UI.state.parties.map(p => `<option value="${esc(p.id)}" ${model.partyId === p.id ? 'selected' : ''}>${esc(p.name)}</option>`).join('')}
            </select>
          </div>
          <div class="field">
            <label class="field-label">Date</label>
            <input class="input" id="bkDate" type="date" value="${esc(model.date)}" />
          </div>
        </div>

        <div class="grid-2">
          <div class="field">
            <label class="field-label">Party Name *</label>
            <input class="input" id="bkPartyName" value="${esc(model.partyName)}" placeholder="e.g. Patel Textiles" />
          </div>
          <div class="field">
            <label class="field-label">Party Phone</label>
            <input class="input" id="bkPartyPhone" type="tel" value="${esc(model.partyPhone)}" placeholder="98250..." />
          </div>
        </div>

        <div class="grid-2">
          <div class="field">
            <label class="field-label">Pickup Location *</label>
            <input class="input" id="bkPickup" value="${esc(model.pickupLocation)}" placeholder="Maskati Market" />
          </div>
          <div class="field">
            <label class="field-label">Drop Location *</label>
            <input class="input" id="bkDrop" value="${esc(model.dropLocation)}" placeholder="Narol GIDC" />
          </div>
        </div>

        ${
          isTaxi
            ? `<div class="field">
                <label class="field-label">Cab Trip Type</label>
                <select class="select" id="bkCabType">
                  <option value="LOCAL" ${model.cabTripType === 'LOCAL' ? 'selected' : ''}>Local Cab</option>
                  <option value="OUTSTATION" ${model.cabTripType === 'OUTSTATION' ? 'selected' : ''}>Outstation</option>
                </select>
              </div>`
            : `<div class="grid-2">
                <div class="field">
                  <label class="field-label">Material Type</label>
                  <input class="input" id="bkMaterial" value="${esc(model.materialType)}" placeholder="Cloth Bales / Hardware" />
                </div>
                <div class="field">
                  <label class="field-label">Fera (Rounds)</label>
                  <input class="input" id="bkFera" type="number" min="1" value="${esc(model.feraCount)}" />
                </div>
              </div>
              <div class="card stack-sm" style="padding:10px">
                <label class="row" style="cursor:pointer">
                  <input type="checkbox" id="bkLabourChk" ${model.labourIncluded ? 'checked' : ''} />
                  <span class="bold">Include Labour (With Labour)</span>
                </label>
                <div id="labourFields" class="grid-3 ${model.labourIncluded ? '' : 'hidden'}">
                  <div class="field"><label class="field-label">Workers</label><input class="input" id="bkLabCount" type="number" min="1" value="${esc(model.labourCount || 1)}" /></div>
                  <div class="field"><label class="field-label">Labour Rs</label><input class="input" id="bkLabRs" type="number" min="0" value="${labSplit.rs}" /></div>
                  <div class="field"><label class="field-label">Ps</label><input class="input" id="bkLabPs" type="number" min="0" max="99" value="${labSplit.ps}" /></div>
                </div>
              </div>`
        }

        <div class="grid-2">
          <div class="field">
            <label class="field-label">Vehicle Category</label>
            <select class="select" id="bkCat">
              ${UI.state.categories.map(cat => `<option value="${esc(cat.name)}" ${model.vehicleCategory === cat.name ? 'selected' : ''}>${esc(cat.name)}</option>`).join('')}
            </select>
          </div>
          <div class="field">
            <label class="field-label">Saved Vehicle</label>
            <select class="select" id="bkVehicleSelect">
              <option value="">-- Enter Manually --</option>
              ${UI.state.vehicles.map(v => `<option value="${esc(v.number)}" ${model.vehicleNumber === v.number ? 'selected' : ''}>${esc(v.number)} (${esc(v.category)})</option>`).join('')}
            </select>
          </div>
        </div>

        <div class="grid-2">
          <div class="field">
            <label class="field-label">Vehicle Number</label>
            <input class="input" id="bkVehNum" value="${esc(model.vehicleNumber)}" placeholder="GJ01XX1234" />
          </div>
          <div class="field">
            <label class="field-label">Assign Driver</label>
            <select class="select" id="bkDriverSelect">
              <option value="">-- Unassigned --</option>
              ${UI.state.drivers.map(d => `<option value="${esc(d.id)}" ${model.driverId === d.id ? 'selected' : ''}>${esc(d.name)} (${esc(d.phone || d.email)})</option>`).join('')}
            </select>
          </div>
        </div>
        <label class="row" style="cursor:pointer">
          <input type="checkbox" id="bkSaveVehToFleet" checked />
          <span class="small muted">Auto-save new vehicle number to Fleet</span>
        </label>

        <div class="grid-2">
          <div class="field"><label class="field-label">Fare (Rs)</label><input class="input" id="bkFareRs" type="number" min="0" value="${fareSplit.rs}" /></div>
          <div class="field"><label class="field-label">Fare (Ps)</label><input class="input" id="bkFarePs" type="number" min="0" max="99" value="${fareSplit.ps}" /></div>
        </div>

        <div class="grid-2">
          <div class="field"><label class="field-label">Toll / Permit (Rs)</label><input class="input" id="bkTollRs" type="number" min="0" value="${tollSplit.rs}" /></div>
          <div class="field"><label class="field-label">Toll (Ps)</label><input class="input" id="bkTollPs" type="number" min="0" max="99" value="${tollSplit.ps}" /></div>
        </div>

        <div class="grid-2">
          <div class="field"><label class="field-label">Challan / Parchi No.</label><input class="input" id="bkChallan" value="${esc(model.challanNumber)}" placeholder="Optional" /></div>
          <div class="field"><label class="field-label">E-Way Bill No.</label><input class="input" id="bkEway" value="${esc(model.ewayBillNumber)}" placeholder="Optional" /></div>
        </div>

        <div class="row-between card" style="padding:10px">
          <label class="row" style="cursor:pointer">
            <input type="checkbox" id="bkGstChk" ${model.applyGst ? 'checked' : ''} />
            <span class="bold">Apply GST (%)</span>
          </label>
          <input class="input" id="bkGstPct" type="number" min="0" max="28" style="width:90px" value="${esc(model.gstPercent || 5)}" />
        </div>

        <div class="row-between" style="background:var(--primary-container);color:var(--primary-container-ink);padding:10px 12px;border-radius:10px">
          <span class="bold">Total Booking Amount</span>
          <span class="bold" id="bkTotalPreview" style="font-size:18px">${esc(C.formatRupees(model.totalAmountPaise))}</span>
        </div>

        <div class="field">
          <label class="field-label">Notes</label>
          <input class="input" id="bkNotes" value="${esc(model.notes)}" placeholder="Extra instructions..." />
        </div>

        <div class="card stack-sm" style="padding:10px">
          <div class="row-between">
            <span class="bold">POD / Challan & Expense Photos</span>
            <select class="select" id="bkAttLabel" style="width:auto;min-height:36px;padding:4px 8px">
              <option value="POD">POD</option>
              <option value="Challan">Challan</option>
              <option value="Toll">Toll Receipt</option>
              <option value="Fuel">Fuel Slip</option>
              <option value="Parking">Parking</option>
            </select>
          </div>
          <label class="btn btn-outline btn-sm" style="cursor:pointer">
            ${C.icon('camera')} Attach / Capture Photo
            <input type="file" id="bkPhotoInput" accept="image/*" class="hidden" />
          </label>
          <div id="bkThumbs">${renderAttachmentsHtml()}</div>
        </div>
      `;
    }

    openModal(
      isNew ? 'New Booking (Auto-Save Draft)' : 'Edit Booking',
      renderFormBody(),
      `<button class="btn btn-outline" id="bkCancelBtn">Cancel</button>
       <button class="btn btn-primary" id="bkSaveBtn">Save Booking</button>`,
      root => {
        function syncFromInputs() {
          const g = id => root.querySelector(`#${id}`);
          model.companyId = g('bkCompany').value;
          model.partyId = g('bkPartySelect').value;
          model.date = g('bkDate').value;
          model.partyName = g('bkPartyName').value;
          model.partyPhone = g('bkPartyPhone').value;
          model.pickupLocation = g('bkPickup').value;
          model.dropLocation = g('bkDrop').value;
          if (model.companyId === 'AMAR_TRAVEL') {
            model.cabTripType = g('bkCabType') ? g('bkCabType').value : 'LOCAL';
          } else {
            model.materialType = g('bkMaterial') ? g('bkMaterial').value : '';
            model.feraCount = Math.max(1, parseInt(g('bkFera')?.value || '1', 10) || 1);
            model.labourIncluded = !!g('bkLabourChk')?.checked;
            if (g('labourFields')) g('labourFields').classList.toggle('hidden', !model.labourIncluded);
            model.labourCount = Math.max(1, parseInt(g('bkLabCount')?.value || '1', 10) || 1);
            model.labourChargePaise = C.paiseFromRsPs(g('bkLabRs')?.value, g('bkLabPs')?.value);
          }
          model.vehicleCategory = g('bkCat').value;
          const rawVehNum = g('bkVehNum').value.toUpperCase();
          if (g('bkVehNum').value !== rawVehNum) g('bkVehNum').value = rawVehNum;
          model.vehicleNumber = rawVehNum.trim();
          const matchedVeh = UI.state.vehicles.find(v => v.number.toUpperCase() === model.vehicleNumber);
          model.vehicleId = matchedVeh ? matchedVeh.id : '';
          model.driverId = g('bkDriverSelect').value;
          const drv = UI.state.drivers.find(d => d.id === model.driverId);
          if (drv) {
            model.driverName = drv.name;
            model.driverPhone = drv.phone || '';
            model.driverEmail = drv.email || '';
          } else if (!model.driverId) {
            model.driverName = '';
            model.driverPhone = '';
            model.driverEmail = '';
          }
          model.farePaise = C.paiseFromRsPs(g('bkFareRs').value, g('bkFarePs').value);
          model.tollPermitPaise = C.paiseFromRsPs(g('bkTollRs').value, g('bkTollPs').value);
          model.challanNumber = g('bkChallan').value;
          model.ewayBillNumber = g('bkEway').value;
          model.applyGst = !!g('bkGstChk').checked;
          model.gstPercent = parseFloat(g('bkGstPct').value || '0') || 0;
          model.notes = g('bkNotes').value;
          model.totalAmountPaise = C.bookingTotalPaise(model);
          g('bkTotalPreview').textContent = C.formatRupees(model.totalAmountPaise);
          if (isNew) {
            UI.state.drafts.booking = model;
            commit(false);
          }
        }

        function wireBody() {
          const clr = root.querySelector('#clearBkDraft');
          if (clr) {
            clr.onclick = () => {
              UI.state.drafts.booking = null;
              commit(false);
              closeModal();
              openBookingModal(null);
            };
          }
          root.querySelector('#bkCompany').onchange = () => {
            syncFromInputs();
            root.querySelector('#modalBody').innerHTML = renderFormBody();
            wireBody();
          };
          root.querySelector('#bkPartySelect').onchange = e => {
            const p = UI.state.parties.find(x => x.id === e.target.value);
            if (p) {
              root.querySelector('#bkPartyName').value = p.name;
              root.querySelector('#bkPartyPhone').value = p.phone || '';
            }
            syncFromInputs();
          };
          root.querySelector('#bkVehicleSelect').onchange = e => {
            const v = UI.state.vehicles.find(x => x.number === e.target.value);
            if (v) {
              root.querySelector('#bkVehNum').value = v.number;
              root.querySelector('#bkCat').value = v.category;
              if (v.defaultDriverId) root.querySelector('#bkDriverSelect').value = v.defaultDriverId;
            }
            syncFromInputs();
          };
          root.querySelectorAll('input, select').forEach(el => {
            if (el.id === 'bkCompany' || el.id === 'bkPhotoInput' || el.id === 'bkAttLabel') return;
            el.addEventListener('input', syncFromInputs);
            el.addEventListener('change', syncFromInputs);
          });

          const photoInput = root.querySelector('#bkPhotoInput');
          if (photoInput) {
            photoInput.onchange = async () => {
              const file = photoInput.files && photoInput.files[0];
              if (!file) return;
              try {
                const dataUrl = await C.compressImageFile(file);
                const label = root.querySelector('#bkAttLabel').value;
                model.attachments = model.attachments || [];
                model.attachments.push({ id: C.uid('att'), label, dataUrl, createdAt: Date.now() });
                root.querySelector('#bkThumbs').innerHTML = renderAttachmentsHtml();
                wireThumbs();
                syncFromInputs();
                toast('Photo attached');
              } catch (_) {
                toast('Could not read image');
              }
            };
          }

          function wireThumbs() {
            root.querySelectorAll('[data-del-att]').forEach(btn => {
              btn.onclick = e => {
                e.stopPropagation();
                const idx = parseInt(btn.getAttribute('data-del-att'), 10);
                model.attachments.splice(idx, 1);
                root.querySelector('#bkThumbs').innerHTML = renderAttachmentsHtml();
                wireThumbs();
                syncFromInputs();
              };
            });
            root.querySelectorAll('[data-view-att]').forEach(card => {
              card.onclick = () => {
                const idx = parseInt(card.getAttribute('data-view-att'), 10);
                const att = model.attachments[idx];
                if (!att) return;
                global.open(att.dataUrl, '_blank');
              };
            });
          }
          wireThumbs();
        }

        wireBody();
        root.querySelector('#bkCancelBtn').onclick = closeModal;
        root.querySelector('#bkSaveBtn').onclick = () => {
          syncFromInputs();
          if (!model.partyName.trim() || !model.pickupLocation.trim() || !model.dropLocation.trim()) {
            toast('Please fill Party Name, Pickup, and Drop location');
            return;
          }
          // Auto-create party if typed manually and not found
          if (!model.partyId) {
            const match = UI.state.parties.find(p => p.name.toLowerCase() === model.partyName.trim().toLowerCase());
            if (match) {
              model.partyId = match.id;
            } else {
              const newParty = {
                id: C.uid('pty'),
                name: model.partyName.trim(),
                phone: model.partyPhone.trim(),
                address: '',
                gstNumber: '',
                notes: ''
              };
              UI.state.parties.push(newParty);
              model.partyId = newParty.id;
            }
          }
          model.updatedAt = Date.now();
          if (model.vehicleNumber && root.querySelector('#bkSaveVehToFleet')?.checked) {
            const existsVeh = UI.state.vehicles.find(v => v.number.toUpperCase() === model.vehicleNumber);
            if (!existsVeh) {
              const newVeh = {
                id: C.uid('veh'),
                companyId: model.companyId || 'HEENA_ROADWAYS',
                number: model.vehicleNumber,
                category: model.vehicleCategory,
                defaultDriverId: model.driverId || '',
                status: 'ACTIVE',
                notes: ''
              };
              UI.state.vehicles.push(newVeh);
              model.vehicleId = newVeh.id;
            } else {
              model.vehicleId = existsVeh.id;
            }
          }
          if (isNew) {
            UI.state.bookings.push(model);
            UI.state.drafts.booking = null;
          } else {
            const idx = UI.state.bookings.findIndex(x => x.id === model.id);
            if (idx >= 0) UI.state.bookings[idx] = model;
          }
          closeModal();
          commit();
          toast('Booking saved');
        };
      }
    );
  }

  // ==================== PARTIES SCREEN ====================
  function renderPartiesScreen() {
    const L = UI.state.language;
    const q = UI.partySearch.trim().toLowerCase();
    const ledgers = C.computePartyLedgers(UI.state).filter(item => {
      if (!q) return true;
      return item.party.name.toLowerCase().includes(q) || (item.party.phone || '').includes(q);
    });

    return `
      <div class="stack">
        <input class="input" id="partySearchInput" type="search" placeholder="Search party name or phone..." value="${esc(UI.partySearch)}" />
        ${
          ledgers.length === 0
            ? `<div class="card muted" style="text-align:center;padding:24px">${esc(C.t(L, 'noPartiesYet'))}</div>`
            : ledgers
                .map(
                  l => `
                <div class="card card-clickable stack-sm" data-open-party="${esc(l.party.id)}">
                  <div class="row-between">
                    <div>
                      <div class="bold" style="font-size:16px">${esc(l.party.name)}</div>
                      <div class="small muted">${esc(l.party.phone || 'No phone')} ${l.party.gstNumber ? `• GST: ${esc(l.party.gstNumber)}` : ''}</div>
                    </div>
                    <div style="text-align:right">
                      <div class="small muted">Pending</div>
                      <div class="bold" style="font-size:16px;color:${l.pendingPaise > 0 ? 'var(--error)' : 'var(--success)'}">${esc(C.formatRupees(l.pendingPaise))}</div>
                    </div>
                  </div>
                  <div class="row-between small muted">
                    <span>Trips: ${l.bookingsCount} • Billed: ${esc(C.formatRupees(l.effectiveBilledPaise, false))} • Paid: ${esc(C.formatRupees(l.totalPaidPaise, false))}</span>
                  </div>
                  <div class="row-wrap">
                    <button type="button" class="btn btn-tonal btn-sm" data-party-remind="${esc(l.party.id)}">${C.icon('whatsapp')} ${esc(C.t(L, 'sendReminder'))}</button>
                    <button type="button" class="btn btn-outline btn-sm" data-party-pay="${esc(l.party.id)}">${esc(C.t(L, 'recordPayment'))}</button>
                    <button type="button" class="btn btn-outline btn-sm" data-party-bill="${esc(l.party.id)}">${esc(C.t(L, 'createBill'))}</button>
                  </div>
                </div>`
                )
                .join('')
        }
      </div>
      <button class="fab" id="fabAddParty">${C.icon('plus')} <span>${esc(C.t(L, 'addParty'))}</span></button>
    `;
  }

  function bindPartiesEvents(root) {
    const search = root.querySelector('#partySearchInput');
    if (search) {
      search.oninput = () => {
        UI.partySearch = search.value;
        render();
        const next = document.getElementById('partySearchInput');
        if (next) {
          next.focus();
          next.setSelectionRange(next.value.length, next.value.length);
        }
      };
    }
    root.querySelector('#fabAddParty').onclick = () => openPartyModal(null);

    root.querySelectorAll('[data-party-remind]').forEach(btn => {
      btn.onclick = e => {
        e.stopPropagation();
        openBalanceReminderModal(btn.getAttribute('data-party-remind'));
      };
    });
    root.querySelectorAll('[data-party-pay]').forEach(btn => {
      btn.onclick = e => {
        e.stopPropagation();
        openPaymentModal(btn.getAttribute('data-party-pay'));
      };
    });
    root.querySelectorAll('[data-party-bill]').forEach(btn => {
      btn.onclick = e => {
        e.stopPropagation();
        openInvoiceModal(null, btn.getAttribute('data-party-bill'));
      };
    });
    root.querySelectorAll('[data-open-party]').forEach(card => {
      card.onclick = () => openPartyDetailModal(card.getAttribute('data-open-party'));
    });
  }

  function openPartyModal(existing) {
    const p = existing
      ? { ...existing }
      : { id: C.uid('pty'), name: '', phone: '', address: '', gstNumber: '', notes: '' };
    openModal(
      existing ? 'Edit Party' : 'Add Market Party',
      `
        <div class="field"><label class="field-label">Party Name *</label><input class="input" id="ptyName" value="${esc(p.name)}" /></div>
        <div class="field"><label class="field-label">Mobile Number</label><input class="input" id="ptyPhone" type="tel" value="${esc(p.phone)}" /></div>
        <div class="field"><label class="field-label">Market / Address</label><input class="input" id="ptyAddr" value="${esc(p.address)}" /></div>
        <div class="field"><label class="field-label">GSTIN (optional)</label><input class="input" id="ptyGst" value="${esc(p.gstNumber)}" /></div>
        <div class="field"><label class="field-label">Notes</label><input class="input" id="ptyNotes" value="${esc(p.notes)}" /></div>
      `,
      `<button class="btn btn-outline" id="ptyCancel">Cancel</button>
       <button class="btn btn-primary" id="ptySave">Save Party</button>`,
      root => {
        root.querySelector('#ptyCancel').onclick = closeModal;
        root.querySelector('#ptySave').onclick = () => {
          p.name = root.querySelector('#ptyName').value.trim();
          p.phone = root.querySelector('#ptyPhone').value.trim();
          p.address = root.querySelector('#ptyAddr').value.trim();
          p.gstNumber = root.querySelector('#ptyGst').value.trim().toUpperCase();
          p.notes = root.querySelector('#ptyNotes').value.trim();
          if (!p.name) {
            toast('Party name is required');
            return;
          }
          if (existing) {
            const idx = UI.state.parties.findIndex(x => x.id === p.id);
            if (idx >= 0) UI.state.parties[idx] = p;
          } else {
            UI.state.parties.push(p);
          }
          closeModal();
          commit();
          toast('Party saved');
        };
      }
    );
  }

  function openPartyDetailModal(partyId) {
    const ledger = C.computePartyLedgers(UI.state).find(l => l.party.id === partyId);
    if (!ledger) return;
    const p = ledger.party;
    const pPayments = UI.state.payments.filter(x => x.partyId === partyId).slice().reverse();
    openModal(
      p.name,
      `
        <div class="kpi-grid">
          <div class="kpi-card"><div class="kpi-label">Total Billed</div><div class="kpi-value">${esc(C.formatRupees(ledger.effectiveBilledPaise, false))}</div></div>
          <div class="kpi-card"><div class="kpi-label">Pending Due</div><div class="kpi-value" style="color:${ledger.pendingPaise > 0 ? 'var(--error)' : 'var(--success)'}">${esc(C.formatRupees(ledger.pendingPaise, false))}</div></div>
        </div>
        <div class="muted small">${esc(p.phone || 'No phone')} • ${esc(p.address || 'Ahmedabad')} ${p.gstNumber ? `• GST: ${esc(p.gstNumber)}` : ''}</div>
        <div class="row-wrap">
          ${p.phone ? `<a class="btn btn-outline btn-sm" href="tel:${esc(p.phone)}">${C.icon('phone')} Call</a>` : ''}
          <button class="btn btn-tonal btn-sm" id="dtRemind">${C.icon('whatsapp')} Balance Reminder</button>
          <button class="btn btn-primary btn-sm" id="dtPay">Record Payment</button>
          <button class="btn btn-outline btn-sm" id="dtEdit">${C.icon('edit')} Edit</button>
          <button class="btn btn-outline btn-sm" style="color:var(--error)" id="dtDel">${C.icon('trash')}</button>
        </div>
        <div class="divider"></div>
        <div class="bold">Payment History (${pPayments.length})</div>
        ${
          pPayments.length === 0
            ? `<div class="muted small">No payments recorded yet.</div>`
            : pPayments.map(pay => `<div class="row-between small"><span>${esc(C.displayDate(pay.date))} • ${esc(pay.mode)} ${pay.reference ? `(${esc(pay.reference)})` : ''}</span><strong>${esc(C.formatRupees(pay.amountPaise))}</strong></div>`).join('')
        }
      `,
      `<button class="btn btn-outline" id="dtClose">Close</button>`,
      root => {
        root.querySelector('#dtClose').onclick = closeModal;
        root.querySelector('#dtRemind').onclick = () => openBalanceReminderModal(partyId);
        root.querySelector('#dtPay').onclick = () => openPaymentModal(partyId);
        root.querySelector('#dtEdit').onclick = () => openPartyModal(p);
        root.querySelector('#dtDel').onclick = () => {
          if (!global.confirm('Delete this party?')) return;
          UI.state.parties = UI.state.parties.filter(x => x.id !== partyId);
          closeModal();
          commit();
        };
      }
    );
  }

  function openPaymentModal(prePartyId) {
    const firstParty = prePartyId || (UI.state.parties[0] ? UI.state.parties[0].id : '');
    openModal(
      'Record Payment',
      `
        <div class="field">
          <label class="field-label">Party *</label>
          <select class="select" id="payParty">
            ${UI.state.parties.map(p => `<option value="${esc(p.id)}" ${p.id === firstParty ? 'selected' : ''}>${esc(p.name)}</option>`).join('')}
          </select>
        </div>
        <div class="field">
          <label class="field-label">Company</label>
          <select class="select" id="payComp">
            ${C.COMPANY_IDS.map(cid => `<option value="${cid}">${esc(companyShort(cid))}</option>`).join('')}
          </select>
        </div>
        <div class="grid-2">
          <div class="field"><label class="field-label">Amount (Rs)</label><input class="input" id="payRs" type="number" min="0" value="0" /></div>
          <div class="field"><label class="field-label">Ps</label><input class="input" id="payPs" type="number" min="0" max="99" value="0" /></div>
        </div>
        <div class="grid-2">
          <div class="field">
            <label class="field-label">Mode</label>
            <select class="select" id="payMode">
              <option value="CASH">Cash</option>
              <option value="UPI">UPI</option>
              <option value="BANK">Bank Transfer</option>
              <option value="CHEQUE">Cheque</option>
            </select>
          </div>
          <div class="field"><label class="field-label">Date</label><input class="input" id="payDate" type="date" value="${C.todayIsoDate()}" /></div>
        </div>
        <div class="field"><label class="field-label">Reference / Note</label><input class="input" id="payRef" placeholder="UPI Ref / Cheque No." /></div>
      `,
      `<button class="btn btn-outline" id="payCancel">Cancel</button>
       <button class="btn btn-primary" id="paySave">Save Payment</button>`,
      root => {
        root.querySelector('#payCancel').onclick = closeModal;
        root.querySelector('#paySave').onclick = () => {
          const partyId = root.querySelector('#payParty').value;
          const companyId = root.querySelector('#payComp').value;
          const amountPaise = C.paiseFromRsPs(root.querySelector('#payRs').value, root.querySelector('#payPs').value);
          if (!partyId || amountPaise <= 0) {
            toast('Select a party and enter an amount > 0');
            return;
          }
          UI.state.payments.push({
            id: C.uid('pay'),
            partyId,
            companyId,
            amountPaise,
            mode: root.querySelector('#payMode').value,
            date: root.querySelector('#payDate').value,
            reference: root.querySelector('#payRef').value.trim(),
            createdAt: Date.now()
          });
          // Allocate against matching unpaid/partial invoices
          let rem = amountPaise;
          UI.state.invoices
            .filter(inv => inv.partyId === partyId && inv.companyId === companyId && inv.status !== 'PAID')
            .forEach(inv => {
              if (rem <= 0) return;
              const due = Math.max(0, Number(inv.totalAmountPaise || 0) - Number(inv.paidPaise || 0));
              const apply = Math.min(rem, due);
              inv.paidPaise = Number(inv.paidPaise || 0) + apply;
              inv.status = inv.paidPaise >= inv.totalAmountPaise ? 'PAID' : 'PARTIAL';
              rem -= apply;
            });
          closeModal();
          commit();
          toast('Payment recorded');
        };
      }
    );
  }

  function openBalanceReminderModal(partyId) {
    const ledger = C.computePartyLedgers(UI.state).find(l => l.party.id === partyId);
    if (!ledger) return;
    let remLang = UI.state.language;
    let remComp = 'HEENA_ROADWAYS';
    let includeBank = true;

    function buildMsg() {
      return C.buildPartyPaymentReminderMessage(
        ledger,
        UI.state.companyConfigs[remComp],
        remLang,
        includeBank
      );
    }

    openModal(
      'One-Tap Balance Reminder',
      `
        <div class="grid-2">
          <div class="field">
            <label class="field-label">Language</label>
            <select class="select" id="remLangSel">
              <option value="EN" ${remLang === 'EN' ? 'selected' : ''}>English</option>
              <option value="HI" ${remLang === 'HI' ? 'selected' : ''}>हिंदी (Hindi)</option>
              <option value="GU" ${remLang === 'GU' ? 'selected' : ''}>ગુજરાતી (Gujarati)</option>
            </select>
          </div>
          <div class="field">
            <label class="field-label">Company Bank / UPI</label>
            <select class="select" id="remCompSel">
              ${C.COMPANY_IDS.map(cid => `<option value="${cid}">${esc(companyShort(cid))}</option>`).join('')}
            </select>
          </div>
        </div>
        <label class="row" style="cursor:pointer">
          <input type="checkbox" id="remBankChk" checked />
          <span class="bold">Include Bank & UPI ID in message</span>
        </label>
        <textarea class="textarea" id="remPreview" rows="7" readonly>${esc(buildMsg())}</textarea>
      `,
      `<button class="btn btn-outline" id="remCopy">Copy Text</button>
       <button class="btn btn-primary" id="remWa">${C.icon('whatsapp')} Send on WhatsApp</button>`,
      root => {
        const refresh = () => {
          remLang = root.querySelector('#remLangSel').value;
          remComp = root.querySelector('#remCompSel').value;
          includeBank = root.querySelector('#remBankChk').checked;
          root.querySelector('#remPreview').value = buildMsg();
        };
        root.querySelector('#remLangSel').onchange = refresh;
        root.querySelector('#remCompSel').onchange = refresh;
        root.querySelector('#remBankChk').onchange = refresh;
        root.querySelector('#remCopy').onclick = async () => {
          try {
            await navigator.clipboard.writeText(root.querySelector('#remPreview').value);
            toast('Reminder copied');
          } catch (_) {}
        };
        root.querySelector('#remWa').onclick = () => {
          C.openWhatsApp(ledger.party.phone || '', root.querySelector('#remPreview').value);
        };
      }
    );
  }

  // ==================== BILLING SCREEN ====================
  function renderBillingScreen() {
    const L = UI.state.language;
    const list = UI.state.invoices
      .filter(inv => UI.companyFilter === 'ALL' || inv.companyId === UI.companyFilter)
      .slice()
      .sort((a, b) => (b.billDate || '').localeCompare(a.billDate || '') || (b.createdAt || 0) - (a.createdAt || 0));

    return `
      <div class="stack">
        ${renderCompanyChips(UI.companyFilter, 'data-bill-comp')}
        ${
          list.length === 0
            ? `<div class="card muted" style="text-align:center;padding:24px">${esc(C.t(L, 'noInvoicesYet'))}</div>`
            : list
                .map(inv => {
                  const bal = Math.max(0, Number(inv.totalAmountPaise || 0) - Number(inv.paidPaise || 0));
                  return `
                  <div class="card stack-sm">
                    <div class="row-between">
                      <div class="row-wrap">${companyBadge(inv.companyId)} <span class="bold">#${esc(inv.invoiceNumber)}</span></div>
                      <span class="status-badge ${inv.status === 'PAID' ? 'status-COMPLETED' : inv.status === 'PARTIAL' ? 'status-STARTED' : 'status-PENDING'}">${esc(inv.status)}</span>
                    </div>
                    <div class="row-between">
                      <div>
                        <div class="bold">${esc(inv.partyName)}</div>
                        <div class="small muted">${esc(C.displayDate(inv.billDate))} • ${(inv.items || []).length} row(s)</div>
                      </div>
                      <div style="text-align:right">
                        <div class="bold" style="font-size:16px">${esc(C.formatRupees(inv.totalAmountPaise))}</div>
                        <div class="small muted">Bal: ${esc(C.formatRupees(bal))}</div>
                      </div>
                    </div>
                    <div class="row-wrap">
                      <button class="btn btn-tonal btn-sm" data-inv-preview="${esc(inv.id)}">${C.icon('billing')} ${esc(C.t(L, 'billBookPreview'))}</button>
                      <button class="btn btn-outline btn-sm" data-inv-print="${esc(inv.id)}">${C.icon('print')} ${esc(C.t(L, 'printPdf'))}</button>
                      <button class="btn btn-outline btn-sm" data-inv-wa="${esc(inv.id)}">${C.icon('whatsapp')} WhatsApp</button>
                      <button class="btn btn-outline btn-sm" data-inv-edit="${esc(inv.id)}">${C.icon('edit')}</button>
                      <button class="btn btn-outline btn-sm" style="color:var(--error)" data-inv-del="${esc(inv.id)}">${C.icon('trash')}</button>
                    </div>
                  </div>`;
                })
                .join('')
        }
      </div>
      <button class="fab" id="fabNewInvoice">${C.icon('plus')} <span>${esc(C.t(L, 'createBill'))}</span></button>
    `;
  }

  function bindBillingEvents(root) {
    root.querySelectorAll('[data-bill-comp]').forEach(btn => {
      btn.onclick = () => {
        UI.companyFilter = btn.getAttribute('data-bill-comp');
        render();
      };
    });
    root.querySelector('#fabNewInvoice').onclick = () => openInvoiceModal(null);
    root.querySelectorAll('[data-inv-preview]').forEach(b => {
      b.onclick = () => {
        const inv = UI.state.invoices.find(x => x.id === b.getAttribute('data-inv-preview'));
        if (inv) openBillBookPreview(inv);
      };
    });
    root.querySelectorAll('[data-inv-print]').forEach(b => {
      b.onclick = () => {
        const inv = UI.state.invoices.find(x => x.id === b.getAttribute('data-inv-print'));
        if (inv) printInvoice(inv);
      };
    });
    root.querySelectorAll('[data-inv-wa]').forEach(b => {
      b.onclick = () => {
        const inv = UI.state.invoices.find(x => x.id === b.getAttribute('data-inv-wa'));
        if (!inv) return;
        const party = UI.state.parties.find(p => p.id === inv.partyId);
        const cfg = UI.state.companyConfigs[inv.companyId];
        C.openWhatsApp(party ? party.phone : '', C.buildInvoiceWhatsAppMessage(inv, cfg));
      };
    });
    root.querySelectorAll('[data-inv-edit]').forEach(b => {
      b.onclick = () => {
        const inv = UI.state.invoices.find(x => x.id === b.getAttribute('data-inv-edit'));
        if (inv) openInvoiceModal(inv);
      };
    });
    root.querySelectorAll('[data-inv-del]').forEach(b => {
      b.onclick = () => {
        const id = b.getAttribute('data-inv-del');
        if (!global.confirm('Delete this invoice?')) return;
        UI.state.invoices = UI.state.invoices.filter(x => x.id !== id);
        commit();
      };
    });
  }

  function openInvoiceModal(existing, prePartyId) {
    const isNew = !existing;
    const defComp = existing ? existing.companyId : UI.companyFilter !== 'ALL' ? UI.companyFilter : 'HEENA_ROADWAYS';
    const defCfg = UI.state.companyConfigs[defComp];
    const defParty = prePartyId ? UI.state.parties.find(p => p.id === prePartyId) : UI.state.parties[0];

    const inv = existing
      ? JSON.parse(JSON.stringify(existing))
      : {
          id: C.uid('inv'),
          companyId: defComp,
          invoiceNumber: String(defCfg.nextInvoiceNo || 101),
          billDate: C.todayIsoDate(),
          partyId: defParty ? defParty.id : '',
          partyName: defParty ? defParty.name : '',
          partyGst: defParty ? defParty.gstNumber || '' : '',
          showGstDetails: false,
          gstPercent: 0,
          ewayBillNumber: '',
          challanNumber: '',
          items: [{ particulars: '', fera: '1', date: C.displayDate(C.todayIsoDate()), amountPaise: 0 }],
          bookingIds: [],
          subtotalPaise: 0,
          gstAmountPaise: 0,
          totalAmountPaise: 0,
          paidPaise: 0,
          status: 'UNPAID',
          createdAt: Date.now()
        };

    function recalc() {
      inv.subtotalPaise = inv.items.reduce((s, it) => s + Number(it.amountPaise || 0), 0);
      inv.gstAmountPaise = inv.showGstDetails && inv.gstPercent > 0 ? Math.round((inv.subtotalPaise * inv.gstPercent) / 100) : 0;
      inv.totalAmountPaise = inv.subtotalPaise + inv.gstAmountPaise;
    }

    function renderRows() {
      return inv.items
        .map((it, idx) => {
          const sp = C.splitRsPs(it.amountPaise);
          return `
            <div class="card stack-sm" style="padding:8px" data-row-idx="${idx}">
              <div class="row-between">
                <span class="small bold">Row #${idx + 1}</span>
                <button type="button" class="icon-btn" style="min-width:34px;min-height:34px;color:var(--error)" data-del-row="${idx}">${C.icon('trash')}</button>
              </div>
              <input class="input" data-f="particulars" value="${esc(it.particulars)}" placeholder="Particulars (Pickup -> Drop / Material)" />
              <div class="grid-3">
                <input class="input" data-f="fera" value="${esc(it.fera)}" placeholder="Fera" />
                <input class="input" data-f="date" value="${esc(it.date)}" placeholder="DD-MM-YYYY" />
                <div class="row" style="gap:4px">
                  <input class="input" data-f="rs" type="number" min="0" value="${sp.rs}" placeholder="Rs" />
                  <input class="input" data-f="ps" type="number" min="0" max="99" value="${sp.ps}" placeholder="Ps" style="width:58px" />
                </div>
              </div>
            </div>`;
        })
        .join('');
    }

    recalc();
    openModal(
      isNew ? 'Create Bill Book Invoice' : `Edit Invoice #${inv.invoiceNumber}`,
      `
        <div class="grid-2">
          <div class="field">
            <label class="field-label">Company</label>
            <select class="select" id="invComp">
              ${C.COMPANY_IDS.map(cid => `<option value="${cid}" ${inv.companyId === cid ? 'selected' : ''}>${esc(companyShort(cid))}</option>`).join('')}
            </select>
          </div>
          <div class="field"><label class="field-label">Invoice No.</label><input class="input" id="invNum" value="${esc(inv.invoiceNumber)}" /></div>
        </div>

        <div class="grid-2">
          <div class="field">
            <label class="field-label">Party</label>
            <select class="select" id="invPartySel">
              <option value="">-- Custom Party --</option>
              ${UI.state.parties.map(p => `<option value="${esc(p.id)}" ${inv.partyId === p.id ? 'selected' : ''}>${esc(p.name)}</option>`).join('')}
            </select>
          </div>
          <div class="field"><label class="field-label">Bill Date</label><input class="input" id="invDate" type="date" value="${esc(inv.billDate)}" /></div>
        </div>

        <div class="grid-2">
          <div class="field"><label class="field-label">M/s (Party Name) *</label><input class="input" id="invPartyName" value="${esc(inv.partyName)}" /></div>
          <div class="field"><label class="field-label">Party GSTIN</label><input class="input" id="invPartyGst" value="${esc(inv.partyGst)}" /></div>
        </div>

        <button type="button" class="btn btn-tonal btn-sm" id="pullTripsBtn">${esc(C.t(UI.state.language, 'pullUnbilled'))}</button>

        <div class="row-between">
          <span class="bold">Bill Rows</span>
          <button type="button" class="btn btn-outline btn-sm" id="addInvRowBtn">${C.icon('plus')} Add Row</button>
        </div>
        <div id="invRowsWrap" class="stack-sm">${renderRows()}</div>

        <div class="card stack-sm" style="padding:10px">
          <label class="row" style="cursor:pointer">
            <input type="checkbox" id="invGstChk" ${inv.showGstDetails ? 'checked' : ''} />
            <span class="bold">Show GST / E-Way / Challan on Bill</span>
          </label>
          <div class="grid-3">
            <div class="field"><label class="field-label">GST %</label><input class="input" id="invGstPct" type="number" min="0" max="28" value="${inv.gstPercent || 0}" /></div>
            <div class="field"><label class="field-label">Challan No.</label><input class="input" id="invChallan" value="${esc(inv.challanNumber)}" /></div>
            <div class="field"><label class="field-label">E-Way Bill</label><input class="input" id="invEway" value="${esc(inv.ewayBillNumber)}" /></div>
          </div>
        </div>

        <div class="row-between" style="background:var(--primary-container);color:var(--primary-container-ink);padding:10px 12px;border-radius:10px">
          <span class="bold">Grand Total</span>
          <span class="bold" id="invGrandTotal" style="font-size:18px">${esc(C.formatRupees(inv.totalAmountPaise))}</span>
        </div>
      `,
      `<button class="btn btn-outline" id="invCancel">Cancel</button>
       <button class="btn btn-tonal" id="invSavePreview">Save & Preview</button>
       <button class="btn btn-primary" id="invSave">Save Bill</button>`,
      root => {
        function updateTotalsUI() {
          recalc();
          root.querySelector('#invGrandTotal').textContent = C.formatRupees(inv.totalAmountPaise);
        }

        function wireRowEvents() {
          root.querySelectorAll('[data-row-idx]').forEach(rowEl => {
            const idx = parseInt(rowEl.getAttribute('data-row-idx'), 10);
            const syncRow = () => {
              inv.items[idx].particulars = rowEl.querySelector('[data-f="particulars"]').value;
              inv.items[idx].fera = rowEl.querySelector('[data-f="fera"]').value;
              inv.items[idx].date = rowEl.querySelector('[data-f="date"]').value;
              inv.items[idx].amountPaise = C.paiseFromRsPs(
                rowEl.querySelector('[data-f="rs"]').value,
                rowEl.querySelector('[data-f="ps"]').value
              );
              updateTotalsUI();
            };
            rowEl.querySelectorAll('input').forEach(inp => (inp.oninput = syncRow));
            rowEl.querySelector('[data-del-row]').onclick = () => {
              inv.items.splice(idx, 1);
              root.querySelector('#invRowsWrap').innerHTML = renderRows();
              wireRowEvents();
              updateTotalsUI();
            };
          });
        }

        wireRowEvents();

        root.querySelector('#invComp').onchange = e => {
          inv.companyId = e.target.value;
          if (isNew) {
            inv.invoiceNumber = String(UI.state.companyConfigs[inv.companyId].nextInvoiceNo || 101);
            root.querySelector('#invNum').value = inv.invoiceNumber;
          }
        };

        root.querySelector('#invPartySel').onchange = e => {
          inv.partyId = e.target.value;
          const p = UI.state.parties.find(x => x.id === inv.partyId);
          if (p) {
            root.querySelector('#invPartyName').value = p.name;
            root.querySelector('#invPartyGst').value = p.gstNumber || '';
          }
        };

        root.querySelector('#addInvRowBtn').onclick = () => {
          inv.items.push({ particulars: '', fera: '1', date: C.displayDate(inv.billDate), amountPaise: 0 });
          root.querySelector('#invRowsWrap').innerHTML = renderRows();
          wireRowEvents();
        };

        root.querySelector('#pullTripsBtn').onclick = () => {
          const pId = root.querySelector('#invPartySel').value;
          const comp = root.querySelector('#invComp').value;
          const unbilled = UI.state.bookings.filter(
            b => !b.billed && b.companyId === comp && (!pId || b.partyId === pId)
          );
          if (unbilled.length === 0) {
            toast('No unbilled trips found for this party & company');
            return;
          }
          inv.items = unbilled.map(b => ({
            particulars: `${b.pickupLocation} to ${b.dropLocation}${b.materialType ? ` (${b.materialType})` : ''}${b.vehicleNumber ? ` - ${b.vehicleNumber}` : ''}`,
            fera: String(b.feraCount || 1),
            date: C.displayDate(b.date),
            amountPaise: Number(b.totalAmountPaise || 0)
          }));
          inv.bookingIds = unbilled.map(b => b.id);
          root.querySelector('#invRowsWrap').innerHTML = renderRows();
          wireRowEvents();
          updateTotalsUI();
          toast(`Pulled ${unbilled.length} unbilled trip(s)`);
        };

        root.querySelector('#invGstChk').onchange = e => {
          inv.showGstDetails = e.target.checked;
          updateTotalsUI();
        };
        root.querySelector('#invGstPct').oninput = e => {
          inv.gstPercent = parseFloat(e.target.value || '0') || 0;
          updateTotalsUI();
        };

        function persistInv(andPreview) {
          inv.companyId = root.querySelector('#invComp').value;
          inv.invoiceNumber = root.querySelector('#invNum').value.trim();
          inv.billDate = root.querySelector('#invDate').value;
          inv.partyId = root.querySelector('#invPartySel').value;
          inv.partyName = root.querySelector('#invPartyName').value.trim();
          inv.partyGst = root.querySelector('#invPartyGst').value.trim().toUpperCase();
          inv.showGstDetails = root.querySelector('#invGstChk').checked;
          inv.gstPercent = parseFloat(root.querySelector('#invGstPct').value || '0') || 0;
          inv.challanNumber = root.querySelector('#invChallan').value.trim();
          inv.ewayBillNumber = root.querySelector('#invEway').value.trim();
          recalc();

          if (!inv.partyName || inv.totalAmountPaise <= 0) {
            toast('Enter Party Name and at least one amount > 0');
            return;
          }
          if (isNew) {
            UI.state.invoices.push(inv);
            const curNo = parseInt(inv.invoiceNumber, 10);
            if (!isNaN(curNo)) {
              UI.state.companyConfigs[inv.companyId].nextInvoiceNo = curNo + 1;
            }
          } else {
            const idx = UI.state.invoices.findIndex(x => x.id === inv.id);
            if (idx >= 0) UI.state.invoices[idx] = inv;
          }
          (inv.bookingIds || []).forEach(bid => {
            const bk = UI.state.bookings.find(x => x.id === bid);
            if (bk) bk.billed = true;
          });
          closeModal();
          commit();
          toast('Invoice saved');
          if (andPreview) openBillBookPreview(inv);
        }

        root.querySelector('#invCancel').onclick = closeModal;
        root.querySelector('#invSave').onclick = () => persistInv(false);
        root.querySelector('#invSavePreview').onclick = () => persistInv(true);
      }
    );
  }

  function buildBillBookHtml(inv) {
    const cfg = UI.state.companyConfigs[inv.companyId] || C.COMPANY_DEFAULTS[inv.companyId];
    const items = inv.items || [];
    const totalRows = Math.max(19, items.length);
    const rowsHtml = [];
    for (let i = 0; i < totalRows; i++) {
      const it = items[i];
      if (it) {
        const sp = C.splitRsPs(it.amountPaise);
        rowsHtml.push(`
          <tr>
            <td style="text-align:center">${i + 1}</td>
            <td>${esc(it.particulars)}</td>
            <td style="text-align:center">${esc(it.fera || '')}</td>
            <td style="text-align:center">${esc(it.date || '')}</td>
            <td style="text-align:right">${esc(C.formatIndianDigits(sp.rs))}</td>
            <td style="text-align:right">${String(sp.ps).padStart(2, '0')}</td>
          </tr>`);
      } else {
        rowsHtml.push(`<tr><td style="height:21px"></td><td></td><td></td><td></td><td></td><td></td></tr>`);
      }
    }
    const grandSplit = C.splitRsPs(inv.totalAmountPaise);

    return `
      <div class="billbook-sheet">
        <div class="billbook-header">
          <div style="font-size:11px;font-weight:700">${esc(cfg.topBannerText || '|| Shree Ganeshay Namah ||')}</div>
          <div style="font-size:20px;font-weight:900;letter-spacing:0.6px;margin:2px 0">${esc(cfg.billTitle)}</div>
          <div style="font-size:10.5px;font-weight:700">${esc(cfg.subtitle)}</div>
          <div style="font-size:10.5px;margin-top:2px">${esc(cfg.address)} • Mob: ${esc(cfg.phone)}</div>
          ${cfg.gstNumber ? `<div style="font-size:10.5px;font-weight:700">GSTIN: ${esc(cfg.gstNumber)}</div>` : ''}
        </div>
        <div style="display:flex;justify-content:space-between;padding:6px 8px;border-bottom:1.5px solid #1E293B;font-size:11.5px">
          <div><strong>M/s:</strong> ${esc(inv.partyName)} ${inv.showGstDetails && inv.partyGst ? `<br/><strong>Party GST:</strong> ${esc(inv.partyGst)}` : ''}</div>
          <div style="text-align:right">
            <strong>${esc(cfg.defaultInvoiceLabel || 'INVOICE')} No.:</strong> ${esc(inv.invoiceNumber)}<br/>
            <strong>Date:</strong> ${esc(C.displayDate(inv.billDate))}
          </div>
        </div>
        ${
          inv.showGstDetails && (inv.challanNumber || inv.ewayBillNumber || inv.gstAmountPaise > 0)
            ? `<div style="padding:4px 8px;border-bottom:1px solid #94A3B8;font-size:10.5px;display:flex;justify-content:space-between;flex-wrap:wrap;gap:8px">
                ${inv.challanNumber ? `<span><strong>Challan:</strong> ${esc(inv.challanNumber)}</span>` : ''}
                ${inv.ewayBillNumber ? `<span><strong>E-Way Bill:</strong> ${esc(inv.ewayBillNumber)}</span>` : ''}
                ${inv.gstAmountPaise > 0 ? `<span><strong>GST (${inv.gstPercent}%):</strong> ${esc(C.formatRupees(inv.gstAmountPaise))}</span>` : ''}
              </div>`
            : ''
        }
        <table class="billbook-table">
          <thead>
            <tr style="background:#F1F5F9">
              <th style="width:42px;text-align:center">Sr.No.</th>
              <th>Particulars</th>
              <th style="width:46px;text-align:center">Fera</th>
              <th style="width:76px;text-align:center">Date</th>
              <th style="width:72px;text-align:right">Rs.</th>
              <th style="width:32px;text-align:right">Ps.</th>
            </tr>
          </thead>
          <tbody>${rowsHtml.join('')}</tbody>
          <tfoot>
            <tr style="background:#F8FAFC;font-weight:800;border-top:1.5px solid #1E293B">
              <td colspan="4" style="text-align:right">TOTAL</td>
              <td style="text-align:right">${esc(C.formatIndianDigits(grandSplit.rs))}</td>
              <td style="text-align:right">${String(grandSplit.ps).padStart(2, '0')}</td>
            </tr>
          </tfoot>
        </table>
        <div style="padding:6px 8px;border-top:1px solid #1E293B;font-size:11px">
          <strong>Rs. in Words:</strong> ${esc(C.amountToWords(inv.totalAmountPaise))}
        </div>
        <div style="display:flex;justify-content:space-between;align-items:flex-end;padding:8px;border-top:1px solid #1E293B;font-size:10.5px;gap:10px">
          <div>
            ${cfg.bankName ? `<div><strong>Bank:</strong> ${esc(cfg.bankName)} (${esc(cfg.accountHolderName || cfg.billTitle)})</div>` : ''}
            ${cfg.accountNumber ? `<div><strong>A/C:</strong> ${esc(cfg.accountNumber)} • <strong>IFSC:</strong> ${esc(cfg.ifscCode)}</div>` : ''}
            ${cfg.upiId ? `<div><strong>UPI:</strong> ${esc(cfg.upiId)}</div>` : ''}
          </div>
          ${cfg.upiQrDataUrl ? `<img src="${cfg.upiQrDataUrl}" alt="UPI QR" style="width:58px;height:58px;object-fit:contain;border:1px solid #CBD5E1" />` : ''}
          <div style="text-align:right;min-width:130px">
            <div style="height:26px"></div>
            <strong>${esc(cfg.signatureLine || `For, ${cfg.billTitle}`)}</strong>
          </div>
        </div>
      </div>
    `;
  }

  function printInvoice(inv) {
    const area = document.getElementById('printArea');
    if (!area) return;
    area.innerHTML = buildBillBookHtml(inv);
    setTimeout(() => global.print(), 120);
  }

  function openBillBookPreview(inv) {
    openModal(
      `Bill Book Preview — #${inv.invoiceNumber}`,
      buildBillBookHtml(inv),
      `<button class="btn btn-outline" id="bbClose">Close</button>
       <button class="btn btn-tonal" id="bbWa">${C.icon('whatsapp')} WhatsApp</button>
       <button class="btn btn-primary" id="bbPrint">${C.icon('print')} Print / Save PDF</button>`,
      root => {
        root.querySelector('#bbClose').onclick = closeModal;
        root.querySelector('#bbPrint').onclick = () => printInvoice(inv);
        root.querySelector('#bbWa').onclick = () => {
          const p = UI.state.parties.find(x => x.id === inv.partyId);
          C.openWhatsApp(p ? p.phone : '', C.buildInvoiceWhatsAppMessage(inv, UI.state.companyConfigs[inv.companyId]));
        };
      }
    );
  }

  // ==================== FLEET & DRIVERS SCREEN ====================
  function renderFleetScreen() {
    const L = UI.state.language;
    const summaries = C.computeDriverSummaries(UI.state);
    const today = C.todayIsoDate();

    let body = '';
    if (UI.fleetTab === 'vehicles') {
      const vq = UI.vehicleSearch.trim().toLowerCase();
      const filteredVehicles = UI.state.vehicles
        .filter(v => UI.companyFilter === 'ALL' || v.companyId === UI.companyFilter)
        .filter(v => {
          if (!vq) return true;
          const drv = UI.state.drivers.find(d => d.id === v.defaultDriverId);
          return [v.number, v.category, v.notes, drv ? drv.name : '']
            .filter(Boolean)
            .some(s => s.toLowerCase().includes(vq));
        });

      body = `
        <input class="input" id="vehicleSearchInput" type="search" placeholder="Search vehicle number, category, driver..." value="${esc(UI.vehicleSearch)}" />
        ${renderCompanyChips(UI.companyFilter, 'data-veh-comp')}
        ${
          filteredVehicles.length === 0
            ? `<div class="card muted" style="text-align:center;padding:24px">${esc(C.t(L, 'noVehiclesYet'))}</div>`
            : filteredVehicles
                .map(v => {
                  const drv = UI.state.drivers.find(d => d.id === v.defaultDriverId);
                  const isMaint = v.status === 'MAINTENANCE';
                  return `
                  <div class="card card-clickable row-between" data-edit-veh="${esc(v.id)}">
                    <div class="flex-1">
                      <div class="row-wrap">
                        ${companyBadge(v.companyId)}
                        <strong style="font-size:16px">${esc(v.number)}</strong>
                        <span class="status-badge ${isMaint ? 'status-PENDING' : 'status-COMPLETED'}">${isMaint ? 'Maintenance' : 'Active'}</span>
                      </div>
                      <div class="small muted">${esc(v.category)} ${drv ? `• Driver: ${esc(drv.name)}` : ''}${v.notes ? ` • ${esc(v.notes)}` : ''}</div>
                    </div>
                    <div class="row">
                      <button type="button" class="btn btn-outline btn-sm" data-edit-veh="${esc(v.id)}">${C.icon('edit')} Edit</button>
                      <button type="button" class="icon-btn" style="color:var(--error)" data-del-veh="${esc(v.id)}">${C.icon('trash')}</button>
                    </div>
                  </div>`;
                })
                .join('')
        }
      `;
    } else if (UI.fleetTab === 'categories') {
      body = UI.state.categories
        .map(
          cat => `
          <div class="card row-between">
            <div>
              <div class="bold">${esc(cat.name)}</div>
              <div class="small muted">${cat.isTaxiCategory ? 'Taxi / Cab' : 'Goods Transport'} ${cat.isDefault ? '• Default' : '• Custom'}</div>
            </div>
            ${cat.isDefault ? '' : `<button class="icon-btn" style="color:var(--error)" data-del-cat="${esc(cat.id)}">${C.icon('trash')}</button>`}
          </div>`
        )
        .join('');
    } else {
      body = summaries.length === 0
        ? `<div class="card muted" style="text-align:center;padding:24px">${esc(C.t(L, 'noDriversYet'))}</div>`
        : summaries
            .map(s => {
              const d = s.driver;
              return `
              <div class="card stack-sm">
                <div class="row-between">
                  <div>
                    <div class="bold" style="font-size:16px">${esc(d.name)}</div>
                    <div class="small muted">${esc(d.phone || '')} ${d.email ? `• ${esc(d.email)}` : ''}${d.defaultVehicleNumber ? ` • 🚛 ${esc(d.defaultVehicleNumber)}` : ''}</div>
                  </div>
                  <div class="row">
                    <button class="icon-btn" data-edit-drv="${esc(d.id)}">${C.icon('edit')}</button>
                    <button class="icon-btn" style="color:var(--error)" data-del-drv="${esc(d.id)}">${C.icon('trash')}</button>
                  </div>
                </div>
                <div class="scroll-x">
                  ${[
                    ['PRESENT', 'Present'],
                    ['HALF_DAY', 'Half-Day'],
                    ['LEAVE', 'Leave'],
                    ['ON_TRIP', 'On-Trip']
                  ]
                    .map(
                      ([code, lbl]) => `<button class="chip ${s.todayStatus === code ? 'selected' : ''}" data-att-drv="${esc(d.id)}" data-att-val="${code}" data-att-date="${today}">${lbl}</button>`
                    )
                    .join('')}
                </div>
                <div class="small muted">
                  Today: <strong>${s.dayTrips}</strong> trips (${s.dayFeras} fera) • Week: <strong>${s.weekTrips}</strong> • Month: <strong>${s.monthTrips}</strong> trips • Est. Salary: <strong>${esc(C.formatRupees(s.monthlySalaryPaise, false))}</strong>
                </div>
              </div>`;
            })
            .join('');
    }

    const fabLabel =
      UI.fleetTab === 'vehicles' ? 'Add Vehicle' : UI.fleetTab === 'categories' ? 'Add Category' : 'Add Driver';

    return `
      <div class="stack">
        <div class="tabs">
          <button class="tab-btn ${UI.fleetTab === 'vehicles' ? 'active' : ''}" data-ftab="vehicles">Vehicles</button>
          <button class="tab-btn ${UI.fleetTab === 'categories' ? 'active' : ''}" data-ftab="categories">Categories</button>
          <button class="tab-btn ${UI.fleetTab === 'drivers' ? 'active' : ''}" data-ftab="drivers">Drivers</button>
        </div>
        ${body}
      </div>
      <button class="fab" id="fabFleetAdd">${C.icon('plus')} <span>${fabLabel}</span></button>
    `;
  }

  function bindFleetEvents(root) {
    const vSearch = root.querySelector('#vehicleSearchInput');
    if (vSearch) {
      vSearch.oninput = () => {
        UI.vehicleSearch = vSearch.value;
        render();
        const next = document.getElementById('vehicleSearchInput');
        if (next) {
          next.focus();
          next.setSelectionRange(next.value.length, next.value.length);
        }
      };
    }
    root.querySelectorAll('[data-veh-comp]').forEach(btn => {
      btn.onclick = () => {
        UI.companyFilter = btn.getAttribute('data-veh-comp');
        render();
      };
    });
    root.querySelectorAll('[data-ftab]').forEach(btn => {
      btn.onclick = () => {
        UI.fleetTab = btn.getAttribute('data-ftab');
        render();
      };
    });
    root.querySelector('#fabFleetAdd').onclick = () => {
      if (UI.fleetTab === 'vehicles') openVehicleModal(null);
      else if (UI.fleetTab === 'categories') openCategoryModal();
      else openDriverModal(null);
    };
    root.querySelectorAll('[data-edit-veh]').forEach(b => {
      b.onclick = e => {
        e.stopPropagation();
        const v = UI.state.vehicles.find(x => x.id === b.getAttribute('data-edit-veh'));
        if (v) openVehicleModal(v);
      };
    });
    root.querySelectorAll('[data-del-veh]').forEach(b => {
      b.onclick = e => {
        e.stopPropagation();
        if (!global.confirm('Delete this vehicle?')) return;
        UI.state.vehicles = UI.state.vehicles.filter(v => v.id !== b.getAttribute('data-del-veh'));
        commit();
        toast('Vehicle deleted');
      };
    });
    root.querySelectorAll('[data-del-cat]').forEach(b => {
      b.onclick = () => {
        UI.state.categories = UI.state.categories.filter(c => c.id !== b.getAttribute('data-del-cat'));
        commit();
      };
    });
    root.querySelectorAll('[data-edit-drv]').forEach(b => {
      b.onclick = () => openDriverModal(UI.state.drivers.find(d => d.id === b.getAttribute('data-edit-drv')));
    });
    root.querySelectorAll('[data-del-drv]').forEach(b => {
      b.onclick = () => {
        if (!global.confirm('Delete this driver?')) return;
        UI.state.drivers = UI.state.drivers.filter(d => d.id !== b.getAttribute('data-del-drv'));
        commit();
        toast('Driver deleted');
      };
    });
    root.querySelectorAll('[data-att-drv]').forEach(b => {
      b.onclick = () => {
        const key = `${b.getAttribute('data-att-drv')}_${b.getAttribute('data-att-date')}`;
        UI.state.attendance[key] = b.getAttribute('data-att-val');
        commit();
      };
    });
  }

  function openVehicleModal(existing) {
    const oldNumber = existing ? String(existing.number || '').trim().toUpperCase() : '';
    const defaultCat = (UI.state.categories[0] && UI.state.categories[0].name) || '3-Wheeler';
    const v = existing
      ? { status: 'ACTIVE', notes: '', ...existing }
      : {
          id: C.uid('veh'),
          companyId: UI.companyFilter !== 'ALL' ? UI.companyFilter : 'HEENA_ROADWAYS',
          number: '',
          category: defaultCat,
          defaultDriverId: '',
          status: 'ACTIVE',
          notes: ''
        };
    openModal(
      existing ? `Edit Vehicle (${oldNumber})` : 'Add Vehicle',
      `
        <div class="field"><label class="field-label">Company</label>
          <select class="select" id="vehComp">${C.COMPANY_IDS.map(cid => `<option value="${cid}" ${v.companyId === cid ? 'selected' : ''}>${esc(companyShort(cid))}</option>`).join('')}</select>
        </div>
        <div class="field"><label class="field-label">Vehicle Number *</label><input class="input" id="vehNum" value="${esc(v.number)}" placeholder="GJ01AB1234" /></div>
        <div class="grid-2">
          <div class="field"><label class="field-label">Category</label>
            <select class="select" id="vehCat">${UI.state.categories.map(c => `<option value="${esc(c.name)}" ${v.category === c.name ? 'selected' : ''}>${esc(c.name)}</option>`).join('')}</select>
          </div>
          <div class="field"><label class="field-label">Status</label>
            <select class="select" id="vehStatus">
              <option value="ACTIVE" ${v.status !== 'MAINTENANCE' ? 'selected' : ''}>Active</option>
              <option value="MAINTENANCE" ${v.status === 'MAINTENANCE' ? 'selected' : ''}>Maintenance</option>
            </select>
          </div>
        </div>
        <div class="field"><label class="field-label">Default Driver</label>
          <select class="select" id="vehDrv"><option value="">-- None --</option>${UI.state.drivers.map(d => `<option value="${esc(d.id)}" ${v.defaultDriverId === d.id ? 'selected' : ''}>${esc(d.name)}</option>`).join('')}</select>
        </div>
        <div class="field"><label class="field-label">Notes (optional)</label><input class="input" id="vehNotes" value="${esc(v.notes || '')}" placeholder="Permit / Insurance / Model notes" /></div>
        ${
          existing
            ? `<label class="row" style="cursor:pointer">
                 <input type="checkbox" id="vehSyncBookings" checked />
                 <span class="small bold">Update vehicle number on existing bookings & drivers</span>
               </label>`
            : ''
        }
      `,
      `<button class="btn btn-outline" id="vehCancel">Cancel</button><button class="btn btn-primary" id="vehSave">${existing ? 'Update & Save Vehicle' : 'Save Vehicle'}</button>`,
      root => {
        const numInput = root.querySelector('#vehNum');
        numInput.oninput = () => {
          numInput.value = numInput.value.toUpperCase();
        };
        root.querySelector('#vehCancel').onclick = closeModal;
        root.querySelector('#vehSave').onclick = () => {
          const newNumber = numInput.value.trim().toUpperCase();
          if (newNumber.length < 2) {
            toast('Please enter a valid vehicle number');
            return;
          }
          const dup = UI.state.vehicles.find(x => x.id !== v.id && String(x.number || '').trim().toUpperCase() === newNumber);
          if (dup) {
            toast(`Vehicle ${newNumber} already exists`);
            return;
          }
          v.companyId = root.querySelector('#vehComp').value;
          v.number = newNumber;
          v.category = root.querySelector('#vehCat').value;
          v.status = root.querySelector('#vehStatus').value;
          v.defaultDriverId = root.querySelector('#vehDrv').value;
          v.notes = root.querySelector('#vehNotes').value.trim();

          if (existing) {
            const i = UI.state.vehicles.findIndex(x => x.id === v.id);
            if (i >= 0) UI.state.vehicles[i] = v;
            const syncAll = root.querySelector('#vehSyncBookings')?.checked;
            if (syncAll && oldNumber && oldNumber !== newNumber) {
              UI.state.bookings.forEach(bk => {
                if (bk.vehicleId === v.id || String(bk.vehicleNumber || '').trim().toUpperCase() === oldNumber) {
                  bk.vehicleId = v.id;
                  bk.vehicleNumber = newNumber;
                  bk.vehicleCategory = v.category;
                }
              });
              UI.state.drivers.forEach(dr => {
                if (dr.defaultVehicleId === v.id || String(dr.defaultVehicleNumber || '').trim().toUpperCase() === oldNumber) {
                  dr.defaultVehicleId = v.id;
                  dr.defaultVehicleNumber = newNumber;
                }
              });
            }
          } else {
            UI.state.vehicles.push(v);
          }
          closeModal();
          commit();
          toast(existing ? `Vehicle ${newNumber} updated & saved` : `Vehicle ${newNumber} saved`);
        };
      }
    );
  }

  function openCategoryModal() {
    openModal(
      'Add Vehicle Category',
      `<div class="field"><label class="field-label">Category Name *</label><input class="input" id="catName" placeholder="e.g. 14ft Eicher" /></div>
       <label class="row"><input type="checkbox" id="catTaxi" /> <span>Taxi / Cab Category</span></label>`,
      `<button class="btn btn-outline" id="catCancel">Cancel</button><button class="btn btn-primary" id="catSave">Add</button>`,
      root => {
        root.querySelector('#catCancel').onclick = closeModal;
        root.querySelector('#catSave').onclick = () => {
          const name = root.querySelector('#catName').value.trim();
          if (!name) return;
          UI.state.categories.push({ id: C.uid('cat'), name, isTaxiCategory: root.querySelector('#catTaxi').checked, isDefault: false });
          closeModal();
          commit();
        };
      }
    );
  }

  function openDriverModal(existing) {
    const d = existing
      ? { defaultVehicleId: '', defaultVehicleNumber: '', ...existing }
      : { id: C.uid('drv'), name: '', phone: '', email: '', defaultVehicleId: '', defaultVehicleNumber: '', dailyWagePaise: 50000, perTripCommissionPaise: 0 };
    openModal(
      existing ? 'Edit Driver' : 'Add Driver',
      `
        <div class="field"><label class="field-label">Driver Name *</label><input class="input" id="drvName" value="${esc(d.name)}" /></div>
        <div class="field"><label class="field-label">Mobile Number *</label><input class="input" id="drvPhone" type="tel" value="${esc(d.phone)}" /></div>
        <div class="field"><label class="field-label">Email (optional)</label><input class="input" id="drvEmail" type="email" value="${esc(d.email)}" /></div>
        <div class="grid-2">
          <div class="field"><label class="field-label">Saved Vehicle</label>
            <select class="select" id="drvVehSel">
              <option value="">-- Custom --</option>
              ${UI.state.vehicles.map(v => `<option value="${esc(v.id)}" ${d.defaultVehicleNumber === v.number ? 'selected' : ''}>${esc(v.number)}</option>`).join('')}
            </select>
          </div>
          <div class="field"><label class="field-label">Default Vehicle No.</label><input class="input" id="drvVehNum" value="${esc(d.defaultVehicleNumber || '')}" placeholder="GJ01XX1234" /></div>
        </div>
        <div class="grid-2">
          <div class="field"><label class="field-label">Daily Wage (Rs)</label><input class="input" id="drvWage" type="number" min="0" value="${Math.floor((d.dailyWagePaise || 0) / 100)}" /></div>
          <div class="field"><label class="field-label">Commission / Trip (Rs)</label><input class="input" id="drvComm" type="number" min="0" value="${Math.floor((d.perTripCommissionPaise || 0) / 100)}" /></div>
        </div>
      `,
      `<button class="btn btn-outline" id="drvCancel">Cancel</button><button class="btn btn-primary" id="drvSave">Save Driver</button>`,
      root => {
        const vehInput = root.querySelector('#drvVehNum');
        vehInput.oninput = () => { vehInput.value = vehInput.value.toUpperCase(); };
        root.querySelector('#drvVehSel').onchange = e => {
          const v = UI.state.vehicles.find(x => x.id === e.target.value);
          if (v) vehInput.value = v.number;
        };
        root.querySelector('#drvCancel').onclick = closeModal;
        root.querySelector('#drvSave').onclick = () => {
          d.name = root.querySelector('#drvName').value.trim();
          d.phone = root.querySelector('#drvPhone').value.trim();
          d.email = root.querySelector('#drvEmail').value.trim();
          d.defaultVehicleNumber = vehInput.value.trim().toUpperCase();
          const mv = UI.state.vehicles.find(v => v.number.toUpperCase() === d.defaultVehicleNumber);
          d.defaultVehicleId = mv ? mv.id : '';
          d.dailyWagePaise = (parseInt(root.querySelector('#drvWage').value || '0', 10) || 0) * 100;
          d.perTripCommissionPaise = (parseInt(root.querySelector('#drvComm').value || '0', 10) || 0) * 100;
          if (!d.name) { toast('Driver name required'); return; }
          if (existing) {
            const i = UI.state.drivers.findIndex(x => x.id === d.id);
            if (i >= 0) UI.state.drivers[i] = d;
          } else UI.state.drivers.push(d);
          closeModal();
          commit();
          toast('Driver saved');
        };
      }
    );
  }

  // ==================== MORE / REPORTS / SETTINGS SCREEN ====================
  function renderMoreScreen() {
    const L = UI.state.language;
    const rep = C.computeReport(UI.state, UI.reportPeriod, UI.companyFilter);
    const drvSummaries = C.computeDriverSummaries(UI.state);

    return `
      <div class="stack">
        <div class="card stack-sm">
          <div class="bold" style="font-size:16px">Reports (${esc(UI.reportPeriod)})</div>
          <div class="tabs">
            ${['DAILY', 'MONTHLY', 'ANNUAL'].map(p => `<button class="tab-btn ${UI.reportPeriod === p ? 'active' : ''}" data-rep-p="${p}">${p}</button>`).join('')}
          </div>
          ${renderCompanyChips(UI.companyFilter, 'data-rep-comp')}
          <div class="kpi-grid">
            <div class="kpi-card"><div class="kpi-label">Trips (Done / Total)</div><div class="kpi-value">${rep.completedTrips} / ${rep.totalTrips}</div></div>
            <div class="kpi-card"><div class="kpi-label">Total Revenue</div><div class="kpi-value" style="color:var(--primary)">${esc(C.formatRupees(rep.totalRevenuePaise, false))}</div></div>
            <div class="kpi-card"><div class="kpi-label">Collected</div><div class="kpi-value" style="color:var(--success)">${esc(C.formatRupees(rep.totalCollectedPaise, false))}</div></div>
            <div class="kpi-card"><div class="kpi-label">Pending</div><div class="kpi-value" style="color:var(--error)">${esc(C.formatRupees(rep.totalPendingPaise, false))}</div></div>
          </div>
          <div class="divider"></div>
          ${C.COMPANY_IDS.map(cid => {
            const cb = rep.byCompany[cid];
            return `<div class="row-between small">${companyBadge(cid)} <span>${cb.trips} trips • Rev: <strong>${esc(C.formatRupees(cb.revenuePaise, false))}</strong></span></div>`;
          }).join('')}
        </div>

        <div class="card stack-sm">
          <div class="bold">Driver Attendance & Salary Summary (This Month)</div>
          ${
            drvSummaries.length === 0
              ? `<div class="muted small">Add drivers in Fleet to track attendance, trips & salary.</div>`
              : drvSummaries
                  .map(s => `<div class="row-between small"><span><strong>${esc(s.driver.name)}</strong> (${s.presentDays}P / ${s.halfDays}H / ${s.monthTrips} trips)</span><strong>${esc(C.formatRupees(s.monthlySalaryPaise, false))}</strong></div>`)
                  .join('')
          }
        </div>

        <div class="card stack-sm">
          <div class="bold">Company Bill Book, Bank & UPI QR Settings</div>
          ${C.COMPANY_IDS.map(cid => `
            <div class="row-between">
              ${companyBadge(cid)}
              <button class="btn btn-outline btn-sm" data-edit-cfg="${cid}">${C.icon('edit')} Configure</button>
            </div>
          `).join('')}
        </div>

        <div class="card stack-sm">
          <div class="bold">App Preferences, Security & Backup</div>
          <div class="row-wrap">
            ${['EN', 'HI', 'GU'].map(code => `<button class="chip ${L === code ? 'selected' : ''}" data-more-lang="${code}">${code === 'EN' ? 'English' : code === 'HI' ? 'हिंदी' : 'ગુજરાતી'}</button>`).join('')}
          </div>
          <div class="grid-2">
            <button class="btn btn-outline" id="moreDarkBtn">${UI.state.darkMode ? 'Light Theme' : 'Dark Theme'}</button>
            <button class="btn btn-outline" id="morePinBtn">Change Admin PIN</button>
            <button class="btn btn-outline" id="morePreviewDrv">Preview Driver View</button>
            <button class="btn btn-outline" id="moreInstallBtn">${C.icon('install')} Install PWA</button>
            <button class="btn btn-tonal" id="exportJsonBtn">Export Backup</button>
            <label class="btn btn-outline" style="cursor:pointer">Import Backup <input type="file" id="importJsonInput" accept="application/json" class="hidden" /></label>
          </div>
          <button class="btn btn-danger" id="moreSignOut">${C.icon('logout')} ${esc(C.t(L, 'signOut'))}</button>
        </div>
      </div>
    `;
  }

  function bindMoreEvents(root) {
    root.querySelectorAll('[data-rep-p]').forEach(b => {
      b.onclick = () => { UI.reportPeriod = b.getAttribute('data-rep-p'); render(); };
    });
    root.querySelectorAll('[data-rep-comp]').forEach(b => {
      b.onclick = () => { UI.companyFilter = b.getAttribute('data-rep-comp'); render(); };
    });
    root.querySelectorAll('[data-edit-cfg]').forEach(b => {
      b.onclick = () => openCompanyConfigModal(b.getAttribute('data-edit-cfg'));
    });
    root.querySelectorAll('[data-more-lang]').forEach(b => {
      b.onclick = () => { UI.state.language = b.getAttribute('data-more-lang'); commit(); };
    });
    root.querySelector('#moreDarkBtn').onclick = () => { UI.state.darkMode = !UI.state.darkMode; applyTheme(); commit(); };
    root.querySelector('#morePinBtn').onclick = openChangePinModal;
    root.querySelector('#morePreviewDrv').onclick = () => {
      UI.adminPreviewDriverId = UI.state.drivers[0] ? UI.state.drivers[0].id : 'PREVIEW_ALL';
      render();
    };
    root.querySelector('#moreInstallBtn').onclick = triggerInstall;
    root.querySelector('#exportJsonBtn').onclick = () => {
      const blob = new Blob([JSON.stringify(UI.state, null, 2)], { type: 'application/json' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `heena-roadline-backup-${C.todayIsoDate()}.json`;
      a.click();
      URL.revokeObjectURL(url);
      toast('Backup exported');
    };
    root.querySelector('#importJsonInput').onchange = e => {
      const file = e.target.files && e.target.files[0];
      if (!file) return;
      const r = new FileReader();
      r.onload = async () => {
        try {
          const parsed = JSON.parse(r.result);
          if (!parsed || !parsed.companyConfigs) throw new Error('Invalid');
          UI.state = parsed;
          await C.saveState(UI.state);
          render();
          toast('Backup restored');
        } catch (_) {
          toast('Invalid backup JSON file');
        }
      };
      r.readAsText(file);
    };
    root.querySelector('#moreSignOut').onclick = () => {
      UI.state.auth = { role: null, driverPhone: '', driverEmail: '', driverName: '' };
      commit();
    };
  }

  function openCompanyConfigModal(cid) {
    const cfg = { ...UI.state.companyConfigs[cid] };
    openModal(
      `Configure ${cfg.displayName}`,
      `
        <div class="field"><label class="field-label">Bill Title</label><input class="input" id="cfgTitle" value="${esc(cfg.billTitle)}" /></div>
        <div class="field"><label class="field-label">Subtitle</label><input class="input" id="cfgSub" value="${esc(cfg.subtitle)}" /></div>
        <div class="field"><label class="field-label">Address</label><input class="input" id="cfgAddr" value="${esc(cfg.address)}" /></div>
        <div class="grid-2">
          <div class="field"><label class="field-label">Phone</label><input class="input" id="cfgPhone" value="${esc(cfg.phone)}" /></div>
          <div class="field"><label class="field-label">GSTIN</label><input class="input" id="cfgGst" value="${esc(cfg.gstNumber)}" /></div>
        </div>
        <div class="grid-2">
          <div class="field"><label class="field-label">Next Invoice No.</label><input class="input" id="cfgInvNo" type="number" value="${cfg.nextInvoiceNo || 101}" /></div>
          <div class="field"><label class="field-label">UPI ID</label><input class="input" id="cfgUpi" value="${esc(cfg.upiId)}" /></div>
        </div>
        <div class="grid-2">
          <div class="field"><label class="field-label">Bank Name</label><input class="input" id="cfgBank" value="${esc(cfg.bankName)}" /></div>
          <div class="field"><label class="field-label">A/C Holder</label><input class="input" id="cfgHolder" value="${esc(cfg.accountHolderName)}" /></div>
        </div>
        <div class="grid-2">
          <div class="field"><label class="field-label">Account Number</label><input class="input" id="cfgAcc" value="${esc(cfg.accountNumber)}" /></div>
          <div class="field"><label class="field-label">IFSC Code</label><input class="input" id="cfgIfsc" value="${esc(cfg.ifscCode)}" /></div>
        </div>
        <div class="row-between">
          <label class="btn btn-outline btn-sm" style="cursor:pointer">${C.icon('camera')} Upload UPI QR <input type="file" id="cfgQrFile" accept="image/*" class="hidden" /></label>
          ${cfg.upiQrDataUrl ? `<img id="cfgQrPrev" src="${cfg.upiQrDataUrl}" style="width:52px;height:52px;object-fit:contain;border:1px solid var(--outline)" />` : `<span id="cfgQrPrev" class="muted small">No QR</span>`}
        </div>
      `,
      `<button class="btn btn-outline" id="cfgCancel">Cancel</button><button class="btn btn-primary" id="cfgSave">Save Settings</button>`,
      root => {
        root.querySelector('#cfgQrFile').onchange = async e => {
          const f = e.target.files && e.target.files[0];
          if (!f) return;
          cfg.upiQrDataUrl = await C.compressImageFile(f, 512, 0.8);
          toast('UPI QR attached');
        };
        root.querySelector('#cfgCancel').onclick = closeModal;
        root.querySelector('#cfgSave').onclick = () => {
          cfg.billTitle = root.querySelector('#cfgTitle').value.trim();
          cfg.subtitle = root.querySelector('#cfgSub').value.trim();
          cfg.address = root.querySelector('#cfgAddr').value.trim();
          cfg.phone = root.querySelector('#cfgPhone').value.trim();
          cfg.gstNumber = root.querySelector('#cfgGst').value.trim().toUpperCase();
          cfg.nextInvoiceNo = parseInt(root.querySelector('#cfgInvNo').value || '101', 10) || 101;
          cfg.upiId = root.querySelector('#cfgUpi').value.trim();
          cfg.bankName = root.querySelector('#cfgBank').value.trim();
          cfg.accountHolderName = root.querySelector('#cfgHolder').value.trim();
          cfg.accountNumber = root.querySelector('#cfgAcc').value.trim();
          cfg.ifscCode = root.querySelector('#cfgIfsc').value.trim().toUpperCase();
          UI.state.companyConfigs[cid] = cfg;
          closeModal();
          commit();
          toast('Company settings saved');
        };
      }
    );
  }

  function openChangePinModal() {
    openModal(
      'Change Admin PIN',
      `
        <div class="field"><label class="field-label">Current PIN</label><input class="input" id="oldPin" type="password" inputmode="numeric" maxlength="6" /></div>
        <div class="field"><label class="field-label">New PIN (4–6 digits)</label><input class="input" id="newPin" type="password" inputmode="numeric" maxlength="6" /></div>
      `,
      `<button class="btn btn-outline" id="pinCancel">Cancel</button><button class="btn btn-primary" id="pinSave">Update PIN</button>`,
      root => {
        root.querySelector('#pinCancel').onclick = closeModal;
        root.querySelector('#pinSave').onclick = async () => {
          const res = await C.changeAdminPin(UI.state, root.querySelector('#oldPin').value, root.querySelector('#newPin').value);
          if (!res.ok) { toast(res.reason); return; }
          closeModal();
          commit();
          toast('Admin PIN updated');
        };
      }
    );
  }

  // ==================== DRIVER RESTRICTED SCREEN ====================
  function renderDriverScreen() {
    const L = UI.state.language;
    const auth = UI.state.auth;
    const isAdminPreview = !!UI.adminPreviewDriverId;
    const matchDriver = b => {
      if (isAdminPreview) {
        return UI.adminPreviewDriverId === 'PREVIEW_ALL' || b.driverId === UI.adminPreviewDriverId;
      }
      const p = (auth.driverPhone || '').replace(/[^\d]/g, '').slice(-10);
      const e = (auth.driverEmail || '').toLowerCase();
      const n = (auth.driverName || '').toLowerCase();
      const bp = (b.driverPhone || '').replace(/[^\d]/g, '').slice(-10);
      return (p && bp && p === bp) || (e && (b.driverEmail || '').toLowerCase() === e) || (n && (b.driverName || '').toLowerCase().includes(n));
    };

    const trips = UI.state.bookings
      .filter(matchDriver)
      .slice()
      .sort((a, b) => (b.date || '').localeCompare(a.date || ''));

    return `
      <div class="app-shell">
        ${renderTopBar(true)}
        <main class="main-content">
          <div class="stack">
            ${
              trips.length === 0
                ? `<div class="card muted" style="text-align:center;padding:28px">No trips assigned to your mobile/email yet.</div>`
                : trips
                    .map(
                      b => `
                    <div class="card stack-sm">
                      <div class="row-between">
                        <div class="row-wrap">${companyBadge(b.companyId)} <span class="small muted">${esc(C.displayDate(b.date))} ${esc(b.time || '')}</span></div>
                        <span class="status-badge status-${esc(b.status)}">${esc(statusLabel(b.status))}</span>
                      </div>
                      <div class="bold" style="font-size:16px">${esc(b.partyName)}</div>
                      <div class="small"><strong>Pickup:</strong> ${esc(b.pickupLocation)}<br/><strong>Drop:</strong> ${esc(b.dropLocation)}</div>
                      <div class="small muted">
                        Vehicle: <strong>${esc(b.vehicleNumber || '-')}</strong> (${esc(b.vehicleCategory || '-')})<br/>
                        ${
                          b.companyId === 'AMAR_TRAVEL'
                            ? `Trip: ${b.cabTripType === 'OUTSTATION' ? 'Outstation Cab' : 'Local Cab'}`
                            : `Material: ${esc(b.materialType || '-')} • Fera: ${b.feraCount || 1} • ${b.labourIncluded ? `${C.t(L, 'withLabour')} (${b.labourCount || 1})` : C.t(L, 'withoutLabour')}`
                        }
                        ${b.challanNumber ? `<br/>Challan: ${esc(b.challanNumber)}` : ''}
                      </div>
                      ${
                        (b.attachments || []).length > 0
                          ? `<div class="thumb-row">${b.attachments.map(a => `<img src="${a.dataUrl}" class="thumb-img" style="width:88px;border-radius:8px;border:1px solid var(--outline)" />`).join('')}</div>`
                          : ''
                      }
                      <div class="row-wrap">
                        ${b.partyPhone ? `<a class="btn btn-outline btn-sm" href="tel:${esc(b.partyPhone)}">${C.icon('phone')} ${esc(C.t(L, 'callParty'))}</a>` : ''}
                        ${b.status === 'PENDING' ? `<button class="btn btn-primary btn-sm" data-drv-start="${esc(b.id)}">${esc(C.t(L, 'startTrip'))}</button>` : ''}
                        ${b.status !== 'COMPLETED' ? `<label class="btn btn-tonal btn-sm" style="cursor:pointer">${C.icon('camera')} ${esc(C.t(L, 'podCompleteTrip'))}<input type="file" accept="image/*" class="hidden" data-drv-pod="${esc(b.id)}" /></label>` : ''}
                        ${b.status !== 'COMPLETED' ? `<button class="btn btn-outline btn-sm" data-drv-done="${esc(b.id)}">${esc(C.t(L, 'completeTrip'))}</button>` : ''}
                        <label class="btn btn-outline btn-sm" style="cursor:pointer">${C.icon('camera')} ${esc(C.t(L, 'attachPhoto'))}<input type="file" accept="image/*" class="hidden" data-drv-att="${esc(b.id)}" /></label>
                      </div>
                    </div>`
                    )
                    .join('')
            }
          </div>
        </main>
      </div>
    `;
  }

  function bindDriverEvents(root) {
    bindTopBarEvents(root);
    root.querySelectorAll('[data-drv-start]').forEach(b => {
      b.onclick = () => {
        const bk = UI.state.bookings.find(x => x.id === b.getAttribute('data-drv-start'));
        if (bk) { bk.status = 'STARTED'; bk.updatedAt = Date.now(); commit(); }
      };
    });
    root.querySelectorAll('[data-drv-done]').forEach(b => {
      b.onclick = () => {
        const bk = UI.state.bookings.find(x => x.id === b.getAttribute('data-drv-done'));
        if (bk) { bk.status = 'COMPLETED'; bk.updatedAt = Date.now(); commit(); }
      };
    });
    root.querySelectorAll('[data-drv-pod]').forEach(inp => {
      inp.onchange = async () => {
        const f = inp.files && inp.files[0];
        const bk = UI.state.bookings.find(x => x.id === inp.getAttribute('data-drv-pod'));
        if (!f || !bk) return;
        const dataUrl = await C.compressImageFile(f);
        bk.attachments = bk.attachments || [];
        bk.attachments.push({ id: C.uid('att'), label: 'POD', dataUrl, createdAt: Date.now() });
        bk.status = 'COMPLETED';
        bk.updatedAt = Date.now();
        commit();
        toast('POD attached & trip completed');
      };
    });
    root.querySelectorAll('[data-drv-att]').forEach(inp => {
      inp.onchange = async () => {
        const f = inp.files && inp.files[0];
        const bk = UI.state.bookings.find(x => x.id === inp.getAttribute('data-drv-att'));
        if (!f || !bk) return;
        const dataUrl = await C.compressImageFile(f);
        bk.attachments = bk.attachments || [];
        bk.attachments.push({ id: C.uid('att'), label: 'Expense/POD', dataUrl, createdAt: Date.now() });
        bk.updatedAt = Date.now();
        commit();
        toast('Photo attached');
      };
    });
  }

  // ==================== ADMIN SHELL & RENDER ROOT ====================
  function renderAdminShell() {
    const L = UI.state.language;
    const navItems = [
      ['home', 'home', C.t(L, 'navHome')],
      ['bookings', 'bookings', C.t(L, 'navBookings')],
      ['parties', 'parties', C.t(L, 'navParties')],
      ['billing', 'billing', C.t(L, 'navBilling')],
      ['fleet', 'fleet', C.t(L, 'navFleet')],
      ['more', 'more', C.t(L, 'navMore')]
    ];
    const navHtml = navItems
      .map(
        ([id, ic, lbl]) => `
        <button class="nav-item ${UI.activeTab === id ? 'active' : ''}" data-nav="${id}">
          ${C.icon(ic)}
          <span>${esc(lbl)}</span>
        </button>`
      )
      .join('');

    let pageHtml = '';
    if (UI.activeTab === 'home') pageHtml = renderDashboard();
    else if (UI.activeTab === 'bookings') pageHtml = renderBookingsScreen();
    else if (UI.activeTab === 'parties') pageHtml = renderPartiesScreen();
    else if (UI.activeTab === 'billing') pageHtml = renderBillingScreen();
    else if (UI.activeTab === 'fleet') pageHtml = renderFleetScreen();
    else pageHtml = renderMoreScreen();

    return `
      <div class="app-shell">
        ${renderTopBar(false)}
        <div class="workspace-body">
          <aside class="side-rail">${navHtml}</aside>
          <main class="main-content">${pageHtml}</main>
        </div>
        <nav class="bottom-nav">${navHtml}</nav>
      </div>
    `;
  }

  function render() {
    const root = document.getElementById('app');
    if (!root || !UI.state) return;
    UI.isStandalone = isStandaloneMode();
    applyTheme();

    if (!UI.state.auth || !UI.state.auth.role) {
      root.innerHTML = renderAuthScreen();
      bindAuthEvents(root);
      return;
    }
    if (UI.state.auth.role === 'DRIVER' || UI.adminPreviewDriverId) {
      root.innerHTML = renderDriverScreen();
      bindDriverEvents(root);
      return;
    }

    root.innerHTML = renderAdminShell();
    bindTopBarEvents(root);
    root.querySelectorAll('[data-nav]').forEach(btn => {
      btn.onclick = () => {
        UI.activeTab = btn.getAttribute('data-nav');
        render();
      };
    });

    if (UI.activeTab === 'home') bindDashboardEvents(root);
    else if (UI.activeTab === 'bookings') bindBookingsEvents(root);
    else if (UI.activeTab === 'parties') bindPartiesEvents(root);
    else if (UI.activeTab === 'billing') bindBillingEvents(root);
    else if (UI.activeTab === 'fleet') bindFleetEvents(root);
    else bindMoreEvents(root);
  }

  async function init() {
    UI.state = await C.loadState();
    applyTheme();
    render();

    const handleHash = () => {
      if (UI.state.auth && UI.state.auth.role === 'ADMIN') {
        if (global.location.hash === '#bookings-new') {
          UI.activeTab = 'bookings';
          render();
          openBookingModal(null);
        } else if (global.location.hash === '#billing-new') {
          UI.activeTab = 'billing';
          render();
          openInvoiceModal(null);
        }
      }
    };
    handleHash();
    global.addEventListener('hashchange', handleHash);
  }

  global.addEventListener('beforeinstallprompt', e => {
    e.preventDefault();
    UI.deferredPrompt = e;
    render();
  });
  global.addEventListener('appinstalled', () => {
    UI.deferredPrompt = null;
    UI.isStandalone = true;
    toast('Heena Roadline Group installed!');
    render();
  });
  global.addEventListener('online', () => {
    UI.syncStatus = 'saved';
    render();
  });
  global.addEventListener('offline', () => {
    UI.syncStatus = 'offline';
    render();
  });

  global.HRApp = { init };
})(window);
