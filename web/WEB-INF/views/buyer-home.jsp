<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isELIgnored="true" %>
<%@ page import="util.JsonUtil" %>
<% String jspNextShow = (String) request.getAttribute("jspNextShow"); if (jspNextShow == null) jspNextShow = "UPCOMING SHOWS"; %>
        <!-- ========================================================================= -->
        <!-- VIEW 1: PUBLIC / PEMBELI EXPERIENCE                                       -->
        <!-- ========================================================================= -->
        <div id="buyer-view">
          <!-- 1. SCROLL-DRIVEN PIXEL GIGSHUB -> 3D STAGE -> ZOOM-IN -> 2D DANCING CROWD -->
          <section id="top" class="hero-dive">
            <div class="hero-sticky pt-16">
              <canvas id="crowd-canvas" class="absolute inset-0 w-full h-full pointer-events-none"></canvas>

              <div
                class="pointer-events-none relative z-10 max-w-7xl w-full mx-auto px-4 sm:px-6 pt-5 flex justify-center">
                <div id="hero-top-pill"
                  class="inline-flex items-center gap-3 px-4 py-1.5 border border-[#232323] bg-[#080808]/80 backdrop-blur-md text-[11px] font-mono-tech uppercase tracking-[0.2em] text-[#a6a6a3] ease-out-expo">
                  <span id="hero-cities">INDONESIA</span>
                  <span class="w-1.5 h-1.5 bg-[#59bf83]"></span>
                  <span class="text-[#59bf83]">LIVE CONCERT TICKETING</span>
                </div>
              </div>

              <div id="hero-headline-wrap"
                class="relative z-10 max-w-7xl w-full mx-auto px-4 sm:px-6 my-auto opacity-0 scale-95 pointer-events-none">
                <div class="font-mono-tech text-xs uppercase tracking-[0.25em] text-[#ea4c9b] mb-3">
                  <span id="hero-headline-cities">INDONESIA</span> · ALL-IN PRICING
                </div>
                <h1 class="font-display text-5xl sm:text-8xl lg:text-[7rem] text-[#f5f3ee] max-w-6xl">
                  FEEL THE CROWD.<br />OWN THE NIGHT.
                </h1>
                <div class="mt-8 flex flex-wrap items-center gap-3">
                  <a href="#concerts"
                    class="font-mono-tech text-xs uppercase tracking-widest px-6 py-3.5 bg-[#f5f3ee] text-[#080808] hover:bg-[#5487f5] ease-out-expo">
                    Explore Lineup &rarr;
                  </a>
                  <a href="#map-section"
                    class="font-mono-tech text-xs uppercase tracking-widest px-6 py-3.5 border border-[#f5f3ee]/40 bg-[#080808]/60 backdrop-blur-sm text-[#f5f3ee] hover:border-[#f5f3ee] ease-out-expo">
                    Nearest Stage
                  </a>
                </div>
              </div>

              <div class="relative z-20 border-t border-[#232323] bg-[#080808]/85 backdrop-blur-md">
                <div class="max-w-7xl mx-auto px-4 sm:px-6 py-3 flex items-center justify-between gap-4">
                  <div class="hidden sm:flex items-center gap-4 font-mono-tech text-xs text-[#a6a6a3]">
                    <span>NEXT: <strong id="next-show-name" class="text-[#f5f3ee]">
                        <%= JsonUtil.escapeHtml(jspNextShow) %>
                      </strong></span>
                    <span class="text-[#3a3a3a]">|</span>
                    <span>
                      <strong id="cd-days" class="text-[#5487f5]">00</strong>D
                      <strong id="cd-hours" class="text-[#f5f3ee] ml-1">00</strong>H
                      <strong id="cd-mins" class="text-[#f5f3ee] ml-1">00</strong>M
                      <strong id="cd-secs" class="text-[#ea4c9b] ml-1">00</strong>S
                    </span>
                  </div>

                  <div id="scroll-cue"
                    class="mx-auto sm:mx-0 flex items-center gap-2.5 font-mono-tech text-[10px] tracking-[0.22em] text-[#a6a6a3] uppercase ease-out-expo">
                    <span class="w-1.5 h-3 bg-[#59bf83] animate-bounce inline-block"></span>
                    <span>Scroll Untuk Masuk Panggung</span>
                  </div>

                  <a href="#marquee-section"
                    class="font-mono-tech text-[11px] uppercase tracking-wider px-3.5 py-2 border border-[#3a3a3a] bg-[#101010] text-[#f5f3ee] hover:border-[#59bf83] hover:text-[#59bf83] ease-out-expo">
                    Skip &darr;
                  </a>
                </div>
              </div>
            </div>
          </section>

          <!-- 2. DYNAMIC AUTO-SCROLLING MARQUEE -->
          <section id="marquee-section"
            class="marquee-wrap bg-[#f5f3ee] text-[#080808] border-y border-[#c9c9c4] overflow-hidden py-5">
            <div id="marquee-track" class="marquee-track font-display text-3xl sm:text-5xl tracking-tight"></div>
          </section>

          <!-- 3. EDITORIAL LINEUP SECTION -->
          <section id="concerts" class="bg-[#080808] py-16 sm:py-24 border-b border-[#232323]">
            <div class="max-w-7xl mx-auto px-4 sm:px-6">
              <div class="reveal flex flex-col lg:flex-row lg:items-end justify-between gap-6 mb-12">
                <div>
                  <div class="font-mono-tech text-xs uppercase tracking-[0.18em] text-[#92928f] mb-3">UPCOMING LINEUP
                  </div>
                  <h2 class="font-display text-4xl sm:text-6xl lg:text-7xl">PICK A STAGE<br />WORTH THE NIGHT.</h2>
                </div>

                <div class="flex flex-col lg:items-end gap-3 w-full lg:w-auto">
                  <div class="relative w-full lg:w-80">
                    <input id="concert-search" type="text" oninput="onSearchConcerts(this.value)"
                      placeholder="Search show, artist, venue, city..."
                      class="w-full px-4 py-2.5 bg-[#101010] border border-[#2a2a2a] font-mono-tech text-xs text-[#f5f3ee] placeholder-[#6b6b68] focus:outline-none focus:border-[#5487f5]" />
                  </div>
                  <div id="city-filter-bar" class="flex flex-wrap gap-2"></div>
                </div>
              </div>

              <div id="concert-list" class="border-t border-[#232323]">
                <div class="py-10 font-mono-tech text-xs text-[#92928f]">Memuat data konser dari gigshub_db...</div>
              </div>
            </div>
          </section>

          <!-- 4. OPENSTREETMAP (LEAFLET) VENUE PIN POINTS -->
          <section id="map-section" class="bg-[#080808] py-16 sm:py-24 border-b border-[#232323]">
            <div class="max-w-7xl mx-auto px-4 sm:px-6">
              <div class="reveal mb-8 flex flex-col md:flex-row md:items-end justify-between gap-4">
                <div>
                  <div class="font-mono-tech text-xs uppercase tracking-[0.18em] text-[#5a5a57] mb-3">NEAREST SHOWS
                  </div>
                  <h2 class="font-display text-4xl sm:text-6xl">FIND SHOWS NEAR YOU.</h2>
                </div>
                <div id="map-city-buttons" class="flex flex-wrap items-center gap-2">
                  <button onclick="detectBrowserGPS()"
                    class="font-mono-tech text-xs px-3.5 py-2 border border-[#59bf83] text-[#59bf83] hover:bg-[#59bf83] hover:text-[#080808] ease-out-expo">&#9678;
                    Detect My GPS</button>
                </div>
              </div>

              <div class="reveal grid grid-cols-1 lg:grid-cols-3 border border-[#232323]">
                <div
                  class="lg:col-span-2 relative h-[380px] sm:h-[440px] border-b lg:border-b-0 lg:border-r border-[#232323]">
                  <div id="leaflet-map" class="w-full h-full z-10"></div>
                </div>
                <div id="pin-detail" class="p-6 flex flex-col justify-between bg-[#121212]">
                  <div class="font-mono-tech text-xs text-[#92928f]">Klik pin konser di peta untuk melihat detail venue
                    &amp;
                    jarak Haversine.</div>
                </div>
              </div>
            </div>
          </section>

          <!-- 5. ACTIVE PROMO DROPS & BUYER FAQ -->
          <section id="promos-faq" class="bg-[#f5f3ee] text-[#080808] py-16 sm:py-24 border-b border-[#dcdcd7]">
            <div class="max-w-7xl mx-auto px-4 sm:px-6 space-y-16">

              <!-- ACTIVE PROMO DROPS (LIVE DARI MYSQL) -->
              <div class="reveal space-y-6">
                <div
                  class="flex flex-col md:flex-row md:items-end justify-between gap-4 border-b border-[#c9c9c4] pb-6">
                  <div>
                    <div class="font-mono-tech text-xs uppercase tracking-[0.18em] text-[#5a5a57] mb-3">ACTIVE PROMO
                      DROPS
                    </div>
                    <h2 class="font-display text-4xl sm:text-6xl">GRAB A CODE.<br />SAVE ON TICKETS.</h2>
                  </div>
                  <p class="text-sm text-[#4a4a47] max-w-md leading-relaxed">
                    Salin kode promo aktif di bawah ini lalu tempel di kolom <strong>Promo</strong> saat checkout
                    sebelum
                    pembayaran.
                  </p>
                </div>
                <div id="public-promo-list" class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
                  <div class="font-mono-tech text-xs text-[#5a5a57] py-6">Memuat promo aktif...</div>
                </div>
                <div id="public-promo-toggle" class="hidden pt-2 flex justify-center"></div>
              </div>

              <!-- BUYER FAQ ACCORDION -->
              <div class="grid grid-cols-1 lg:grid-cols-12 gap-10 pt-4 border-t border-[#c9c9c4]">
                <div class="lg:col-span-5 reveal pt-4">
                  <div class="font-mono-tech text-xs uppercase tracking-[0.18em] text-[#5a5a57] mb-3">BUYER GUIDE &amp;
                    FAQ
                  </div>
                  <h2 class="font-display text-4xl sm:text-6xl">ALL-IN PRICING.<br />NO HIDDEN FEES.</h2>
                  <p class="text-sm sm:text-base text-[#4a4a47] mt-4 leading-relaxed">
                    Harga tiket yang tertera adalah harga final. Bayar aman via Midtrans dan langsung dapatkan Live QR
                    Pass
                    untuk masuk gate konser.
                  </p>
                </div>
                <div class="lg:col-span-7 border-t border-[#c9c9c4] lg:border-t-0 reveal">
                  <div class="accordion-item border-b border-[#c9c9c4]" data-open="true">
                    <button onclick="toggleAccordion(this)"
                      class="accordion-trigger w-full py-5 flex items-center justify-between text-left gap-4 ease-out-expo">
                      <span class="font-display text-xl sm:text-2xl">01. BAGAIMANA CARA BAYAR &amp; BATAS
                        WAKTUNYA?</span>
                      <span class="accordion-icon font-mono-tech text-lg ease-out-expo">&rsaquo;</span>
                    </button>
                    <div class="accordion-body pb-5 text-sm text-[#4a4a47] leading-relaxed">
                      Pilih konser dan tier tiket yang diinginkan, lalu bayar melalui popup <strong>Midtrans</strong>
                      (mendukung QRIS, Virtual Account BCA/BRI/BNI/Mandiri, GoPay, dan kartu). Selesaikan pembayaran
                      dalam
                      waktu <strong>10 menit</strong> — jika melewati batas waktu, pesanan otomatis dibatalkan dan kuota
                      tiket
                      kembali tersedia.
                    </div>
                  </div>
                  <div class="accordion-item border-b border-[#c9c9c4]" data-open="false">
                    <button onclick="toggleAccordion(this)"
                      class="accordion-trigger w-full py-5 flex items-center justify-between text-left gap-4 ease-out-expo">
                      <span class="font-display text-xl sm:text-2xl">02. KAPAN E-TICKET QR CODE DITERBITKAN?</span>
                      <span class="accordion-icon font-mono-tech text-lg ease-out-expo">&rsaquo;</span>
                    </button>
                    <div class="accordion-body hidden pb-5 text-sm text-[#4a4a47] leading-relaxed">
                      Begitu pembayaran terverifikasi <strong>LUNAS</strong>, Live QR Pass langsung tampil di layar dan
                      tersimpan otomatis di menu <strong>My Tickets</strong> pada akun kamu.
                    </div>
                  </div>
                  <div class="accordion-item border-b border-[#c9c9c4]" data-open="false">
                    <button onclick="toggleAccordion(this)"
                      class="accordion-trigger w-full py-5 flex items-center justify-between text-left gap-4 ease-out-expo">
                      <span class="font-display text-xl sm:text-2xl">03. BAGAIMANA PROSES CHECK-IN DI GATE
                        KONSER?</span>
                      <span class="accordion-icon font-mono-tech text-lg ease-out-expo">&rsaquo;</span>
                    </button>
                    <div class="accordion-body hidden pb-5 text-sm text-[#4a4a47] leading-relaxed">
                      Buka menu <strong>My Tickets</strong>, klik tiket konser kamu untuk memunculkan QR Code ukuran
                      penuh,
                      lalu tunjukkan ke petugas gate. Setiap QR hanya berlaku untuk <strong>satu kali scan</strong> agar
                      aman
                      dari duplikasi tiket.
                    </div>
                  </div>
                  <div class="accordion-item border-b border-[#c9c9c4]" data-open="false">
                    <button onclick="toggleAccordion(this)"
                      class="accordion-trigger w-full py-5 flex items-center justify-between text-left gap-4 ease-out-expo">
                      <span class="font-display text-xl sm:text-2xl">04. BAGAIMANA CARA MEMAKAI KODE PROMO?</span>
                      <span class="accordion-icon font-mono-tech text-lg ease-out-expo">&rsaquo;</span>
                    </button>
                    <div class="accordion-body hidden pb-5 text-sm text-[#4a4a47] leading-relaxed">
                      Klik tombol <strong>COPY CODE</strong> pada kartu promo aktif di atas, lalu tempel di kolom
                      <strong>Promo</strong> pada panel Checkout dan tekan <strong>OK</strong>. Potongan harga akan
                      langsung
                      diterapkan sebelum kamu lanjut ke Midtrans.
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </section>
        </div>
