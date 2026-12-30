<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isELIgnored="true" %>
        <!-- TOP SCROLL PROGRESS LINE -->
        <div id="scroll-progress"
          class="fixed top-0 left-0 h-[2px] w-0 bg-gradient-to-r from-[#5487f5] via-[#ea4c9b] to-[#59bf83] z-50 transition-[width] duration-75">
        </div>

        <!-- STICKY BLURRED NAVBAR -->
        <header class="fixed top-0 left-0 right-0 z-40 border-b border-[#232323] bg-[#080808]/85 backdrop-blur-md">
          <div class="max-w-7xl mx-auto px-4 sm:px-6 h-16 flex items-center justify-between gap-4">
            <a href="#top" class="flex items-center gap-3 group">
              <span
                class="inline-flex items-center justify-center w-9 h-9 bg-transparent border-2 border-[#f5f3ee] text-[#f5f3ee] font-display text-xl group-hover:bg-[#f5f3ee] group-hover:text-[#080808] ease-out-expo">
                G
              </span>
              <span class="font-display text-xl tracking-tight">GIGSHUB</span>
            </a>

            <!-- BUYER / PUBLIC NAV -->
            <nav id="nav-buyer-links"
              class="hidden md:flex items-center gap-7 text-xs font-mono-tech uppercase tracking-wider text-[#a6a6a3]">
              <a href="#concerts" class="hover:text-[#f5f3ee] ease-out-expo">Lineup</a>
              <a href="#map-section" class="hover:text-[#f5f3ee] ease-out-expo">Venue Map</a>
              <a href="#promos-faq" class="hover:text-[#f5f3ee] ease-out-expo">Promos &amp; FAQ</a>
              <button id="nav-orders-btn" onclick="openOrdersDrawer()"
                class="hidden text-[#59bf83] hover:text-[#f5f3ee] ease-out-expo uppercase">My Tickets</button>
            </nav>

            <!-- ADMIN NAV (Muncul khusus saat login sebagai ADMIN) -->
            <nav id="nav-admin-links"
              class="hidden md:flex items-center gap-6 text-xs font-mono-tech uppercase tracking-wider text-[#a6a6a3]">
              <button onclick="switchAdminTab('concerts')" class="admin-nav-btn text-[#f5f3ee]"
                data-tab="concerts">Konser</button>
              <button onclick="switchAdminTab('tickets')" class="admin-nav-btn hover:text-[#f5f3ee]"
                data-tab="tickets">Tiket</button>
              <button onclick="switchAdminTab('promos')" class="admin-nav-btn hover:text-[#f5f3ee]"
                data-tab="promos">Promo</button>
              <button onclick="switchAdminTab('checkin')" class="admin-nav-btn text-[#59bf83] hover:text-[#f5f3ee]"
                data-tab="checkin">Gate QR Scanner</button>
            </nav>

            <div class="flex items-center gap-3">
              <span id="scroll-pct" class="hidden sm:inline font-mono-tech text-[11px] text-[#92928f]">00%</span>
              <button id="nav-auth-btn" onclick="handleNavAuthClick()"
                class="font-mono-tech text-xs uppercase tracking-wider px-4 min-h-[38px] border border-[#f5f3ee]/60 text-[#f5f3ee] hover:bg-[#f5f3ee] hover:text-[#080808] ease-out-expo active:scale-[0.98]">
                Sign In
              </button>
            </div>
          </div>
        </header>
