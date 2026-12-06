/* ==========================================================================
   Cohesive 24px-Grid SVG Icon System (currentColor)
   - Outline default, Solid filled active variants
   - Stroke 1.5px beside regular text, 2px beside medium/semibold labels
   ========================================================================== */
(function (global) {
  const FC = (global.FC = global.FC || {});

  const PATHS = {
    // 5 Main Navigation Tabs (Outline + Solid)
    fridge: {
      stroke: true,
      d: '<rect x="5" y="2.5" width="14" height="19" rx="2.5"/><path d="M5 9.5h14M8.5 5.5v1.8M8.5 12.5v3.5"/>'
    },
    fridgeSolid: {
      fill: true,
      d: '<path fill-rule="evenodd" clip-rule="evenodd" d="M7.5 2A3 3 0 0 0 4.5 5v4h15V5a3 3 0 0 0-3-3h-9Zm1 3.5a.75.75 0 0 1 .75.75v1.25a.75.75 0 0 1-1.5 0V6.25A.75.75 0 0 1 8.5 5.5Zm-4 5v8.5a3 3 0 0 0 3 3h9a3 3 0 0 0 3-3v-8.5h-15Zm4 2a.75.75 0 0 1 .75.75v3a.75.75 0 0 1-1.5 0v-3a.75.75 0 0 1 .75-.75Z"/>'
    },
    bowl: {
      stroke: true,
      d: '<path d="M3.5 11.5h17a8.5 8.5 0 0 1-17 0Z"/><path d="M8.5 7.5c0-1.6 1.5-1.8 1.5-3.5M14 7.5c0-1.6 1.5-1.8 1.5-3.5M8 20h8"/>'
    },
    bowlSolid: {
      fill: true,
      d: '<path d="M8.5 8.2a.75.75 0 0 1-.75-.75c0-1.15.56-1.74.96-2.16.33-.35.54-.58.54-1.29a.75.75 0 0 1 1.5 0c0 1.15-.56 1.74-.96 2.16-.33.35-.54.58-.54 1.29a.75.75 0 0 1-.75.75Zm5.5 0a.75.75 0 0 1-.75-.75c0-1.15.56-1.74.96-2.16.33-.35.54-.58.54-1.29a.75.75 0 0 1 1.5 0c0 1.15-.56 1.74-.96 2.16-.33.35-.54.58-.54 1.29a.75.75 0 0 1-.75.75Z"/><path d="M3 11.5a.75.75 0 0 1 .75-.75h16.5a.75.75 0 0 1 .75.75 9 9 0 0 1-18 0ZM8 19.25a.75.75 0 0 0 0 1.5h8a.75.75 0 0 0 0-1.5H8Z"/>'
    },
    checklist: {
      stroke: true,
      d: '<path d="M9.5 6.5h10M9.5 12h10M9.5 17.5h10"/><path d="M4 6.5l1.2 1.2L7.5 5.3M4 12l1.2 1.2 2.3-2.4M4 17.5l1.2 1.2 2.3-2.4"/>'
    },
    checklistSolid: {
      fill: true,
      d: '<path fill-rule="evenodd" clip-rule="evenodd" d="M6 3a3 3 0 0 0-3 3v12a3 3 0 0 0 3 3h12a3 3 0 0 0 3-3V6a3 3 0 0 0-3-3H6Zm10.53 6.28a.75.75 0 0 0-1.06-1.06l-4.47 4.47-1.97-1.97a.75.75 0 1 0-1.06 1.06l2.5 2.5a.75.75 0 0 0 1.06 0l5-5Z"/>'
    },
    compass: {
      stroke: true,
      d: '<circle cx="12" cy="12" r="9"/><path d="M15.2 8.8l-1.8 4.6-4.6 1.8 1.8-4.6 4.6-1.8Z"/>'
    },
    compassSolid: {
      fill: true,
      d: '<path fill-rule="evenodd" clip-rule="evenodd" d="M12 2.25c-5.385 0-9.75 4.365-9.75 9.75s4.365 9.75 9.75 9.75 9.75-4.365 9.75-9.75S17.385 2.25 12 2.25Zm3.87 5.88a.75.75 0 0 1 .18.78l-1.92 4.8a.75.75 0 0 1-.42.42l-4.8 1.92a.75.75 0 0 1-.96-.96l1.92-4.8a.75.75 0 0 1 .42-.42l4.8-1.92a.75.75 0 0 1 .78.18ZM12 11a1 1 0 1 0 0 2 1 1 0 0 0 0-2Z"/>'
    },
    user: {
      stroke: true,
      d: '<circle cx="12" cy="8.2" r="3.7"/><path d="M4.5 20c1.2-3.7 4-5.5 7.5-5.5s6.3 1.8 7.5 5.5"/>'
    },
    userSolid: {
      fill: true,
      d: '<path d="M12 3.75a4.25 4.25 0 1 0 0 8.5 4.25 4.25 0 0 0 0-8.5ZM4.25 19.6a.75.75 0 0 0 .71.9h14.08a.75.75 0 0 0 .71-.9c-1.15-3.95-4.18-6.1-7.75-6.1s-6.6 2.15-7.75 6.1Z"/>'
    },

    // Heart (Outline + Solid)
    heart: {
      stroke: true,
      d: '<path d="M12 20s-7-4.5-7-10a4.1 4.1 0 0 1 7-2.8A4.1 4.1 0 0 1 19 10c0 5.5-7 10-7 10Z"/>'
    },
    heartSolid: {
      fill: true,
      d: '<path d="M12 20.6a.9.9 0 0 1-.5-.15C10.9 20.06 4.25 15.65 4.25 10A4.85 4.85 0 0 1 12 6.14 4.85 4.85 0 0 1 19.75 10c0 5.65-6.65 10.06-7.25 10.45a.9.9 0 0 1-.5.15Z"/>'
    },

    // Utility Icons
    plus: { stroke: true, d: '<path d="M12 5v14M5 12h14"/>' },
    minus: { stroke: true, d: '<path d="M5.5 12h13"/>' },
    x: { stroke: true, d: '<path d="M6.5 6.5l11 11M17.5 6.5l-11 11"/>' },
    check: { stroke: true, d: '<path d="M5 12.5l4.5 4.5 9.5-9.5"/>' },
    checkCircle: { stroke: true, d: '<circle cx="12" cy="12" r="9"/><path d="M8.5 12.2l2.4 2.4 4.8-5"/>' },
    receipt: { stroke: true, d: '<path d="M6 3.5h12v17l-2-1.4-2 1.4-2-1.4-2 1.4-2-1.4-2 1.4v-17Z"/><path d="M9 8h6M9 12h6M9 16h3.5"/>' },
    camera: { stroke: true, d: '<rect x="3.5" y="7" width="17" height="12.5" rx="2.5"/><circle cx="12" cy="13.2" r="3.2"/><path d="M8.8 7l1.2-2.5h4L15.2 7"/>' },
    barcode: { stroke: true, d: '<path d="M4 7.5V5a1 1 0 0 1 1-1h2.5M16.5 4H19a1 1 0 0 1 1 1v2.5M20 16.5V19a1 1 0 0 1-1 1h-2.5M7.5 20H5a1 1 0 0 1-1-1v-2.5M7.5 9v6M10.5 9v6M13.5 9v6M16.5 9v6"/>' },
    bell: { stroke: true, d: '<path d="M6.5 15.5c1-1.2 1.3-3 1.3-5.2a4.2 4.2 0 1 1 8.4 0c0 2.2.3 4 1.3 5.2H6.5Z"/><path d="M10.2 18.5a2 2 0 0 0 3.6 0"/>' },
    chevronRight: { stroke: true, d: '<path d="M9.5 6.5l5.5 5.5-5.5 5.5"/>' },
    chevronLeft: { stroke: true, d: '<path d="M14.5 6.5L9 12l5.5 5.5"/>' },
    chevronDown: { stroke: true, d: '<path d="M6.5 9.5l5.5 5.5 5.5-5.5"/>' },
    alert: { stroke: true, d: '<path d="M12 4L21 19.5H3L12 4Z"/><path d="M12 10v4.2M12 17h.01"/>' },
    info: { stroke: true, d: '<circle cx="12" cy="12" r="9"/><path d="M12 11v5M12 8h.01"/>' },
    clock: { stroke: true, d: '<circle cx="12" cy="12" r="9"/><path d="M12 7.5V12l3 2"/>' },
    sparkle: { stroke: true, d: '<path d="M12 3.5l1.6 4.4L18 9.5l-4.4 1.6L12 15.5l-1.6-4.4L6 9.5l4.4-1.6 1.6-4.4Z"/><path d="M18 15.5l.8 2 2 .8-2 .8-.8 2-.8-2-2-.8 2-.8.8-2Z"/>' },
    search: { stroke: true, d: '<circle cx="11" cy="11" r="6.5"/><path d="M19.5 19.5l-3.8-3.8"/>' },
    shield: { stroke: true, d: '<path d="M12 3.5l7 2.8v5.2c0 4.6-2.9 7.8-7 9.2-4.1-1.4-7-4.6-7-9.2V6.3l7-2.8Z"/><path d="M9.5 12.2l1.8 1.8 3.5-3.8"/>' },
    trash: { stroke: true, d: '<path d="M4.5 7h15M9.5 7V4.5h5V7M7.5 7l.8 12.5h7.4L16.5 7"/>' },
    sun: { stroke: true, d: '<circle cx="12" cy="12" r="4"/><path d="M12 3v2M12 19v2M3 12h2M19 12h2M5.6 5.6l1.4 1.4M17 17l1.4 1.4M18.4 5.6L17 7M7 17l-1.4 1.4"/>' },
    moon: { stroke: true, d: '<path d="M19.5 14.5A7.5 7.5 0 0 1 9.5 4.5a7.5 7.5 0 1 0 10 10Z"/>' },
    wifiOff: { stroke: true, d: '<path d="M4 4l16 16M8.5 16.5a5 5 0 0 1 7 0M5.2 13a9.5 9.5 0 0 1 4.2-2.2M14.6 10.8a9.5 9.5 0 0 1 4.2 2.2M12 19.5h.01"/>' },
    lock: { stroke: true, d: '<rect x="5" y="10.5" width="14" height="9.5" rx="2"/><path d="M8.5 10.5V7.5a3.5 3.5 0 1 1 7 0v3"/>' },
    snowflake: { stroke: true, d: '<path d="M12 3v18M4.2 7.5l15.6 9M19.8 7.5l-15.6 9"/>' },
    thermometer: { stroke: true, d: '<path d="M14 14.8V5a2 2 0 1 0-4 0v9.8a3.5 3.5 0 1 0 4 0Z"/>' },
    thumbUp: { stroke: true, d: '<path d="M7 10.5V19H4.5a1 1 0 0 1-1-1v-6.5a1 1 0 0 1 1-1H7Zm0 0l3.2-6.2a1.4 1.4 0 0 1 2.5.8V9h5a1.8 1.8 0 0 1 1.7 2.3l-1.5 6a1.8 1.8 0 0 1-1.7 1.7H7"/>' },
    thumbDown: { stroke: true, d: '<path d="M7 13.5V5H4.5a1 1 0 0 0-1 1v6.5a1 1 0 0 0 1 1H7Zm0 0l3.2 6.2a1.4 1.4 0 0 0 2.5-.8V15h5a1.8 1.8 0 0 0 1.7-2.3l-1.5-6A1.8 1.8 0 0 0 16.2 5H7"/>' },
    refresh: { stroke: true, d: '<path d="M4.5 12a7.5 7.5 0 0 1 13-5.2L19.5 9M19.5 4.5V9H15M19.5 12a7.5 7.5 0 0 1-13 5.2L4.5 15M4.5 19.5V15H9"/>' },
    edit: { stroke: true, d: '<path d="M4 16.5V20h3.5L18.2 9.3l-3.5-3.5L4 16.5Z"/><path d="M13 7.5l3.5 3.5"/>' },
    wechat: {
      fill: true,
      d: '<path d="M9.4 4.5C5.6 4.5 2.5 7.1 2.5 10.3c0 1.8 1 3.4 2.5 4.4l-.6 2 2.2-1.1c.9.2 1.8.4 2.8.4.3 0 .6 0 .9-.1-.2-.5-.3-1.1-.3-1.7 0-2.9 2.7-5.2 6.2-5.2.3 0 .6 0 .9.1-.8-2.6-3.9-4.6-7.7-4.6Zm-2.3 4.2a.9.9 0 1 1 0 1.8.9.9 0 0 1 0-1.8Zm4.4 0a.9.9 0 1 1 0 1.8.9.9 0 0 1 0-1.8Z"/><path d="M16.2 10.2c-3.1 0-5.7 2-5.7 4.6 0 2.5 2.6 4.6 5.7 4.6.7 0 1.4-.1 2-.3l1.7.9-.5-1.6c1.4-.9 2.2-2.2 2.2-3.6 0-2.6-2.4-4.6-5.4-4.6Zm-1.8 3.6a.75.75 0 1 1 0 1.5.75.75 0 0 1 0-1.5Zm3.6 0a.75.75 0 1 1 0 1.5.75.75 0 0 1 0-1.5Z"/>'
    }
  };

  function icon(name, opts) {
    const o = opts || {};
    const size = o.size || 20;
    const stroke = o.stroke || 1.75;
    const cls = o.cls ? ' class="' + o.cls + '"' : '';
    const def = PATHS[name];
    if (!def) return '';
    if (def.fill) {
      return '<svg' + cls + ' width="' + size + '" height="' + size + '" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">' + def.d + '</svg>';
    }
    return '<svg' + cls + ' width="' + size + '" height="' + size + '" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="' + stroke + '" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' + def.d + '</svg>';
  }

  function dualIcon(outlineName, solidName, isActive, extraOpts) {
    const o = extraOpts || {};
    const size = o.size || 22;
    const stroke = o.stroke || 1.6;
    return (
      '<span class="icon-swap" style="width:' + size + 'px;height:' + size + 'px">' +
      '<span class="icon-swap-layer ' + (isActive ? 'is-hidden' : 'is-shown') + '">' + icon(outlineName, { size: size, stroke: stroke }) + '</span>' +
      '<span class="icon-swap-layer is-overlay ' + (isActive ? 'is-shown' : 'is-hidden') + '">' + icon(solidName, { size: size }) + '</span>' +
      '</span>'
    );
  }

  FC.Icons = { icon: icon, dualIcon: dualIcon };
})(window);
