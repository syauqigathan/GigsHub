<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isELIgnored="true" %>
        <!-- ========================================================================= -->
        <!-- DRAWERS & MODALS (SEMUA PAKAI data-lenis-prevent AGAR SCROLL TIDAK TEMBUS)-->
        <!-- ========================================================================= -->

        <!-- CHECKOUT DRAWER -->
        <div id="checkout-drawer" data-lenis-prevent class="hidden fixed inset-0 z-50 bg-black/75 backdrop-blur-sm">
          <div onclick="closeDrawer('checkout-drawer')" class="absolute inset-0"></div>
          <div data-lenis-prevent
            class="drawer-panel absolute right-0 top-0 bottom-0 w-full max-w-lg bg-[#101010] border-l border-[#232323] flex flex-col justify-between overflow-y-auto overscroll-contain">
            <div>
              <div
                class="p-6 border-b border-[#232323] flex items-center justify-between sticky top-0 bg-[#101010] z-10">
                <div>
                  <div id="d-konser-id" class="font-mono-tech text-[11px] uppercase text-[#5487f5]"></div>
                  <h3 id="d-konser-nama" class="font-display text-2xl sm:text-3xl"></h3>
                </div>
                <button onclick="closeDrawer('checkout-drawer')"
                  class="font-mono-tech text-xs px-3 py-2 border border-[#3a3a3a] hover:bg-[#f5f3ee] hover:text-[#080808]">ESC</button>
              </div>

              <div id="d-step-checkout" class="p-6 space-y-6">
                <div>
                  <div class="font-mono-tech text-[11px] uppercase tracking-wider text-[#92928f] mb-2.5">1. TIER TIKET
                  </div>
                  <div id="d-ticket-options" class="space-y-2.5"></div>
                </div>

                <div class="grid grid-cols-2 gap-4">
                  <div>
                    <label class="block font-mono-tech text-[11px] uppercase tracking-wider text-[#92928f] mb-2">2.
                      JUMLAH</label>
                    <div class="flex border border-[#3a3a3a]">
                      <button onclick="changeQty(-1)"
                        class="px-4 py-2.5 bg-[#080808] hover:bg-[#232323] font-mono-tech">-</button>
                      <input id="d-qty" type="number" min="1" value="1" oninput="onQtyInput(this.value)"
                        onblur="onQtyBlur(this)"
                        class="w-full text-center bg-[#101010] font-mono-tech text-sm focus:outline-none" />
                      <button onclick="changeQty(1)"
                        class="px-4 py-2.5 bg-[#080808] hover:bg-[#232323] font-mono-tech">+</button>
                    </div>
                  </div>
                  <div>
                    <label class="block font-mono-tech text-[11px] uppercase tracking-wider text-[#92928f] mb-2">3.
                      PROMO</label>
                    <div class="flex">
                      <input id="d-promo" type="text" placeholder="EARLYBIRD"
                        class="w-full px-3 py-2.5 bg-[#080808] border border-[#3a3a3a] font-mono-tech text-xs uppercase focus:outline-none focus:border-[#f5f3ee]" />
                      <button onclick="applyPromo()"
                        class="px-3 bg-[#f5f3ee] text-[#080808] font-mono-tech text-xs uppercase">OK</button>
                    </div>
                    <div id="d-promo-msg" class="font-mono-tech text-[11px] mt-1 text-[#92928f]"></div>
                    <div id="d-promo-chips" class="flex flex-wrap gap-1.5 mt-2"></div>
                  </div>
                </div>

                <div>
                  <div class="font-mono-tech text-[11px] uppercase tracking-wider text-[#92928f] mb-2.5">4. PAYMENT
                    GATEWAY
                  </div>
                  <div class="p-3.5 border border-[#5487f5]/50 bg-[#080808] flex items-center justify-between gap-3">
                    <div>
                      <div class="font-mono-tech text-xs text-[#f5f3ee] font-bold">MIDTRANS SNAP</div>
                      <div class="font-mono-tech text-[10px] text-[#a6a6a3] mt-0.5">QRIS · Virtual Account
                        (BCA/BRI/BNI/Mandiri) · GoPay · Card</div>
                    </div>
                    <span id="d-gateway-badge"
                      class="font-mono-tech text-[10px] px-2 py-1 border border-[#59bf83] text-[#59bf83] uppercase shrink-0">INSTANT</span>
                  </div>
                </div>

                <div class="p-4 bg-[#080808] border border-[#232323] space-y-1.5 font-mono-tech text-xs">
                  <div class="flex justify-between text-[#92928f]"><span>SUBTOTAL</span><span id="d-subtotal">Rp
                      0</span>
                  </div>
                  <div class="flex justify-between text-[#59bf83]"><span>DISKON PROMO</span><span id="d-discount">- Rp
                      0</span></div>
                  <div class="flex justify-between text-lg font-bold text-[#f5f3ee] pt-2 border-t border-[#232323]">
                    <span>TOTAL</span><span id="d-total">Rp 0</span>
                  </div>
                </div>

                <div id="d-checkout-err" class="font-mono-tech text-xs text-[#ea4c9b]"></div>

                <button id="d-pay-btn" onclick="completePayment()"
                  class="w-full py-4 bg-[#59bf83] text-[#080808] font-display text-xl tracking-wide hover:bg-[#f5f3ee] ease-out-expo active:scale-[0.98]">
                  PAY WITH MIDTRANS &rarr;
                </button>
              </div>

              <!-- MENUNGGU PEMBAYARAN MIDTRANS (PENDING) -->
              <div id="d-step-pending" class="hidden p-6 space-y-5">
                <div class="border border-[#ffb547]/60 bg-[#080808] p-5 space-y-4">
                  <div class="flex items-center justify-between border-b border-[#232323] pb-3">
                    <span
                      class="font-mono-tech text-[11px] uppercase bg-[#ffb547] text-[#080808] px-2.5 py-1 font-bold">PENDING
                      PAYMENT</span>
                    <span id="pend-order-id" class="font-mono-tech text-xs text-[#5487f5]"></span>
                  </div>
                  <div>
                    <h4 id="pend-konser" class="font-display text-2xl"></h4>
                    <p id="pend-total" class="font-mono-tech text-sm text-[#59bf83] mt-1"></p>
                  </div>
                  <p id="pend-status-msg" class="font-mono-tech text-xs text-[#a6a6a3] leading-relaxed">
                    Selesaikan pembayaran pada popup Midtrans. Status dicek otomatis setiap beberapa detik.
                  </p>
                  <div class="space-y-2.5 pt-2">
                    <button onclick="reopenMidtransSnap()"
                      class="w-full py-3.5 bg-[#5487f5] text-[#080808] font-mono-tech text-xs uppercase tracking-widest font-bold hover:bg-[#f5f3ee] ease-out-expo">
                      Buka Popup Midtrans Lagi &rarr;
                    </button>
                    <button onclick="verifyPendingPayment(true)"
                      class="w-full py-3 border border-[#59bf83] text-[#59bf83] font-mono-tech text-xs uppercase tracking-widest hover:bg-[#59bf83] hover:text-[#080808] ease-out-expo">
                      Cek Status Pembayaran Sekarang
                    </button>
                  </div>
                </div>
                <button onclick="closeDrawer('checkout-drawer')"
                  class="w-full py-3 border border-[#232323] font-mono-tech text-xs uppercase tracking-widest text-[#92928f] hover:text-[#f5f3ee]">
                  Tutup (Bisa Lanjut dari My Tickets)
                </button>
              </div>

              <!-- E-TICKET DENGAN QR CODE ASLI -->
              <div id="d-step-eticket" class="hidden p-6 space-y-5">
                <div class="bg-[#f5f3ee] text-[#080808] border border-[#c9c9c4]">
                  <div class="h-2.5 eticket-live-strip"></div>
                  <div class="p-6 space-y-4">
                    <div class="flex items-center justify-between border-b border-[#c9c9c4] pb-3">
                      <span class="font-mono-tech text-[11px] uppercase bg-[#080808] text-[#59bf83] px-2.5 py-1">LIVE QR
                        PASS
                        · LUNAS</span>
                      <span id="et-clock" class="font-mono-tech text-xs text-[#4a4a47]"></span>
                    </div>
                    <div>
                      <div class="font-mono-tech text-[11px] text-[#5a5a57]">OFFICIAL ENTRY PASS</div>
                      <h4 id="et-konser" class="font-display text-3xl mt-1"></h4>
                      <p id="et-fasilitas" class="font-mono-tech text-xs text-[#4a4a47] mt-1"></p>
                    </div>
                    <div class="flex justify-center py-3 bg-white border border-[#dcdcd7]">
                      <div id="et-qr-box"></div>
                    </div>
                    <div class="p-4 bg-[#080808] text-[#f5f3ee] font-mono-tech text-xs space-y-1">
                      <div class="flex justify-between text-[#92928f]"><span>GATE CHECK-IN CODE</span><span
                          id="et-ref"></span></div>
                      <div id="et-code" class="text-base text-[#59bf83] tracking-wider break-all pt-1"></div>
                    </div>
                  </div>
                </div>
                <button onclick="closeDrawer('checkout-drawer')"
                  class="w-full py-3.5 border border-[#3a3a3a] font-mono-tech text-xs uppercase tracking-widest hover:bg-[#f5f3ee] hover:text-[#080808] ease-out-expo">
                  Back to Lineup
                </button>
              </div>
            </div>
          </div>
        </div>

        <!-- MY TICKETS DRAWER (KLIK TIKET -> TAMPIL QR PASS FULL) -->
        <div id="orders-drawer" data-lenis-prevent class="hidden fixed inset-0 z-50 bg-black/75 backdrop-blur-sm">
          <div onclick="closeDrawer('orders-drawer')" class="absolute inset-0"></div>
          <div data-lenis-prevent
            class="drawer-panel absolute right-0 top-0 bottom-0 w-full max-w-lg bg-[#101010] border-l border-[#232323] overflow-y-auto overscroll-contain p-6 space-y-4">
            <div
              class="flex items-center justify-between border-b border-[#232323] pb-4 sticky top-0 bg-[#101010] z-10">
              <h3 class="font-display text-3xl">MY TICKETS</h3>
              <button onclick="closeDrawer('orders-drawer')"
                class="font-mono-tech text-xs px-3 py-2 border border-[#3a3a3a]">ESC</button>
            </div>
            <div id="orders-list" class="space-y-4"></div>
          </div>
        </div>

        <!-- QR E-TICKET DETAIL MODAL (DIBUKA SAAT KLIK TIKET DI MY TICKETS) -->
        <div id="qr-ticket-modal" data-lenis-prevent
          class="hidden fixed inset-0 z-[60] bg-black/85 backdrop-blur-md flex items-center justify-center p-4">
          <div onclick="closeQrTicketModal()" class="absolute inset-0"></div>
          <div class="relative w-full max-w-md bg-[#f5f3ee] text-[#080808] border border-[#c9c9c4]">
            <div class="h-2.5 eticket-live-strip"></div>
            <div class="p-6 space-y-4">
              <div class="flex items-center justify-between border-b border-[#c9c9c4] pb-3">
                <span id="qt-status"
                  class="font-mono-tech text-[11px] uppercase bg-[#080808] text-[#59bf83] px-2.5 py-1">LIVE
                  QR PASS</span>
                <button onclick="closeQrTicketModal()"
                  class="font-mono-tech text-xs px-2.5 py-1 border border-[#080808]">ESC</button>
              </div>
              <div>
                <div id="qt-order-id" class="font-mono-tech text-[11px] text-[#5a5a57]"></div>
                <h4 id="qt-konser" class="font-display text-3xl mt-1"></h4>
                <p id="qt-fasilitas" class="font-mono-tech text-xs text-[#4a4a47] mt-1"></p>
              </div>
              <div class="flex flex-col items-center justify-center py-4 bg-white border border-[#dcdcd7]">
                <div id="qt-qr-box"></div>
                <span class="font-mono-tech text-[10px] text-[#5a5a57] mt-2">TUNJUKKAN QR INI KE ADMIN GATE
                  SCANNER</span>
              </div>
              <div class="p-3.5 bg-[#080808] text-[#59bf83] font-mono-tech text-sm text-center tracking-widest"
                id="qt-code">
              </div>
            </div>
          </div>
        </div>
