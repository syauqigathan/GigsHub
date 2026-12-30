<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isELIgnored="true" %>
  <%@ page
    import="java.util.List, model.Konser, model.Pengguna, service.KelolaKonser, servlet.AuthServlet, util.JsonUtil" %>
    <% KelolaKonser jspKelolaKonser=new KelolaKonser(); List<Konser> jspKonserList = jspKelolaKonser.lihatSemua();
      int jspTotalKonser = jspKonserList.size();
      String jspNextShow = jspTotalKonser > 0
      ? jspKonserList.get(0).getNamaKonser().toUpperCase()
      : "UPCOMING SHOWS";
      Pengguna jspSessionUser = (Pengguna) session.getAttribute("user");
      String jspSessionUserJson = AuthServlet.userToJson(jspSessionUser);
    request.setAttribute("jspNextShow", jspNextShow);
      %>
      <!DOCTYPE html>
      <html lang="id">

      <head>
        <meta charset="UTF-8" />
        <meta name="viewport" content="width=device-width, initial-scale=1.0" />
        <title>GigsHub — Live Concert Ticketing (<%= jspTotalKonser %> Shows)</title>
        <script>
          window.__CTX__ = "<%= request.getContextPath() %>";
          window.__GIGSHUB_SESSION_USER__ = <%= jspSessionUserJson %>;
        </script>
        <script src="https://cdn.tailwindcss.com"></script>
        <!-- Lenis Smooth Scroll, QR Code Generator & QR Scanner -->
        <script src="https://cdn.jsdelivr.net/npm/lenis@1.1.18/dist/lenis.min.js"></script>
        <script src="https://cdnjs.cloudflare.com/ajax/libs/qrcodejs/1.0.0/qrcode.min.js"></script>
        <script src="https://cdnjs.cloudflare.com/ajax/libs/html5-qrcode/2.3.8/html5-qrcode.min.js"></script>
        <!-- Leaflet.js (OpenStreetMap) dimuat terakhir agar window.L tidak tertimpa -->
        <link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/leaflet@1.9.4/dist/leaflet.css" />
        <script src="https://cdn.jsdelivr.net/npm/leaflet@1.9.4/dist/leaflet.js"></script>
        <style>
          * {
            box-sizing: border-box;
            border-radius: 0 !important;
          }

          body {
            margin: 0;
            padding: 0;
            background-color: #080808;
            color: #f5f3ee;
            font-family: ui-sans-serif, system-ui, -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
            overflow-x: hidden;
            -webkit-font-smoothing: antialiased;
          }

          .font-display {
            font-weight: 900;
            text-transform: uppercase;
            letter-spacing: -0.04em;
            line-height: 0.86;
          }

          .font-mono-tech {
            font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
            font-variant-numeric: tabular-nums;
          }

          .ease-out-expo {
            transition: all 0.35s cubic-bezier(0.16, 1, 0.3, 1);
          }

          /* Scroll-Dive Sticky Hero */
          .hero-dive {
            height: 260vh;
            position: relative;
            background: #080808;
          }

          .hero-sticky {
            position: sticky;
            top: 0;
            height: 100vh;
            overflow: hidden;
            display: flex;
            flex-direction: column;
            justify-content: space-between;
          }

          /* Seamless Auto Marquee */
          @keyframes marqueeAuto {
            0% {
              transform: translateX(0);
            }

            100% {
              transform: translateX(-50%);
            }
          }

          .marquee-track {
            display: flex;
            width: max-content;
            animation: marqueeAuto 22s linear infinite;
            will-change: transform;
          }

          .marquee-wrap:hover .marquee-track {
            animation-play-state: paused;
          }

          /* Editorial Poster Rows */
          .poster-row {
            border-bottom: 1px solid #232323;
            transition: background-color 0.3s cubic-bezier(0.16, 1, 0.3, 1);
            position: relative;
          }

          .poster-row::before {
            content: "";
            position: absolute;
            left: 0;
            top: 0;
            bottom: 0;
            width: 0;
            background: var(--track-color, #f5f3ee);
            transition: width 0.35s cubic-bezier(0.16, 1, 0.3, 1);
          }

          .poster-row:hover {
            background-color: #111111;
          }

          .poster-row:hover::before {
            width: 6px;
          }

          .poster-row:hover .row-title {
            transform: translateX(10px);
            color: var(--track-color, #f5f3ee);
          }

          .poster-row:hover .row-cta {
            background-color: var(--track-color, #f5f3ee);
            color: #080808;
            border-color: var(--track-color, #f5f3ee);
          }

          /* Scroll Reveal */
          .reveal {
            opacity: 0;
            transform: translateY(24px);
            transition: opacity 0.65s cubic-bezier(0.16, 1, 0.3, 1), transform 0.65s cubic-bezier(0.16, 1, 0.3, 1);
          }

          .reveal.in-view {
            opacity: 1;
            transform: translateY(0);
          }

          /* Drawers & Modals */
          .drawer-panel {
            transform: translateX(100%);
            transition: transform 0.4s cubic-bezier(0.16, 1, 0.3, 1);
          }

          .drawer-open .drawer-panel {
            transform: translateX(0);
          }

          .auth-card {
            transform: translateY(16px) scale(0.97);
            opacity: 0;
            transition: transform 0.35s cubic-bezier(0.16, 1, 0.3, 1), opacity 0.3s ease;
          }

          .auth-open .auth-card {
            transform: translateY(0) scale(1);
            opacity: 1;
          }

          /* Live E-Ticket Strip */
          @keyframes ticketWave {
            0% {
              background-position: 0% 50%;
            }

            50% {
              background-position: 100% 50%;
            }

            100% {
              background-position: 0% 50%;
            }
          }

          .eticket-live-strip {
            background: linear-gradient(90deg, #5487f5, #ea4c9b, #59bf83, #ffb547, #5487f5);
            background-size: 300% 100%;
            animation: ticketWave 4s linear infinite;
          }

          /* Leaflet Dark Theme Overrides */
          .leaflet-container {
            background: #0b0d10;
            font-family: ui-monospace, monospace;
          }

          .leaflet-tile-pane {
            filter: invert(100%) hue-rotate(180deg) brightness(92%) contrast(92%) saturate(70%);
          }

          .leaflet-popup-content-wrapper,
          .leaflet-popup-tip {
            background: #080808 !important;
            color: #f5f3ee !important;
            border: 1px solid #3a3a3a;
            box-shadow: none !important;
          }

          .leaflet-control-zoom a {
            background: #080808 !important;
            color: #f5f3ee !important;
            border-color: #232323 !important;
          }

          /* Accordion */
          .accordion-item[data-open="true"] .accordion-trigger {
            color: #59bf83;
          }

          .accordion-item[data-open="true"] .accordion-icon {
            transform: rotate(90deg);
            color: #59bf83;
          }

          /* Dark theme calendar picker & clean number inputs */
          input[type="date"] {
            color-scheme: dark;
            cursor: pointer;
          }

          input[type="number"]::-webkit-inner-spin-button,
          input[type="number"]::-webkit-outer-spin-button {
            -webkit-appearance: none;
            margin: 0;
          }

          input[type="number"] {
            -moz-appearance: textfield;
          }
        </style>
      </head>

      <body class="bg-[#080808] text-[#f5f3ee] selection:bg-[#ea4c9b] selection:text-[#080808]">
  <jsp:include page="/WEB-INF/views/navbar.jsp" />
  <jsp:include page="/WEB-INF/views/buyer-home.jsp" />
  <jsp:include page="/WEB-INF/views/admin-dashboard.jsp" />
  <jsp:include page="/WEB-INF/views/checkout-tickets.jsp" />
  <jsp:include page="/WEB-INF/views/auth-modal.jsp" />

  <script src="<%= request.getContextPath() %>/app.js"></script>
</body>
</html>
