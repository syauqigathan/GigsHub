<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isELIgnored="true" %>
        <!-- ========================================================================= -->
        <!-- VIEW 2: DEDICATED FULL-PAGE ADMIN COMMAND CENTER (KHUSUS ROLE ADMIN)      -->
        <!-- ========================================================================= -->
        <div id="admin-view" class="hidden min-h-screen pt-24 pb-20 px-4 sm:px-6 bg-[#080808]">
          <div class="max-w-7xl mx-auto space-y-8">
            <!-- Admin Header & Mobile Tabs -->
            <div class="border-b border-[#232323] pb-6 flex flex-col lg:flex-row lg:items-end justify-between gap-5">
              <div>
                <div class="font-mono-tech text-xs uppercase tracking-[0.22em] text-[#ea4c9b] mb-2">ADMIN COMMAND CENTER
                </div>
                <h1 class="font-display text-4xl sm:text-6xl">MANAGE GIGSHUB.</h1>
                <p id="admin-welcome" class="font-mono-tech text-xs text-[#a6a6a3] mt-2"></p>
              </div>
              <div class="flex flex-wrap gap-2">
                <button onclick="switchAdminTab('concerts')" data-tab="concerts"
                  class="admin-tab-btn font-mono-tech text-xs uppercase px-4 py-2.5 border border-[#f5f3ee] bg-[#f5f3ee] text-[#080808]">01.
                  Konser</button>
                <button onclick="switchAdminTab('tickets')" data-tab="tickets"
                  class="admin-tab-btn font-mono-tech text-xs uppercase px-4 py-2.5 border border-[#232323] text-[#a6a6a3] hover:border-[#f5f3ee]">02.
                  Tiket</button>
                <button onclick="switchAdminTab('promos')" data-tab="promos"
                  class="admin-tab-btn font-mono-tech text-xs uppercase px-4 py-2.5 border border-[#232323] text-[#a6a6a3] hover:border-[#f5f3ee]">03.
                  Promo</button>
                <button onclick="switchAdminTab('checkin')" data-tab="checkin"
                  class="admin-tab-btn font-mono-tech text-xs uppercase px-4 py-2.5 border border-[#59bf83] text-[#59bf83] hover:bg-[#59bf83] hover:text-[#080808]">04.
                  Gate QR Scanner</button>
              </div>
            </div>

            <!-- ADMIN TAB 1: KELOLA KONSER (AUTO-ID + INTERACTIVE MAP PICKER + EDIT/DELETE) -->
            <div id="admin-tab-concerts" class="grid grid-cols-1 lg:grid-cols-12 gap-8">
              <div class="lg:col-span-6 border border-[#232323] bg-[#101010] p-6 space-y-4">
                <div class="flex items-center justify-between border-b border-[#232323] pb-3">
                  <h2 id="ac-form-title" class="font-display text-2xl text-[#5487f5]">TAMBAH KONSER BARU</h2>
                  <button id="ac-cancel-edit" onclick="resetConcertForm()"
                    class="hidden font-mono-tech text-[11px] px-2.5 py-1 border border-[#3a3a3a] text-[#a6a6a3]">BATAL
                    EDIT</button>
                </div>
                <input type="hidden" id="ac-id" value="" />
                <div class="font-mono-tech text-[11px] text-[#59bf83]">ID Konser dibuat otomatis oleh sistem (mis.
                  KSR-003).
                </div>

                <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
                  <div>
                    <label class="block font-mono-tech text-[10px] text-[#92928f] mb-1">NAMA KONSER</label>
                    <input id="ac-nama" type="text" placeholder="Bandung Soundfest 2026"
                      class="w-full px-3 py-2.5 bg-[#080808] border border-[#2a2a2a] text-xs focus:outline-none focus:border-[#5487f5]" />
                  </div>
                  <div>
                    <label class="block font-mono-tech text-[10px] text-[#92928f] mb-1">ARTIS / LINEUP</label>
                    <input id="ac-artis" type="text" placeholder="Hindia & Reality Club"
                      class="w-full px-3 py-2.5 bg-[#080808] border border-[#2a2a2a] text-xs focus:outline-none focus:border-[#5487f5]" />
                  </div>
                  <div>
                    <label class="block font-mono-tech text-[10px] text-[#92928f] mb-1">TANGGAL KONSER</label>
                    <input id="ac-tgl" type="date" value="2027-01-20" onclick="this.showPicker && this.showPicker()"
                      class="w-full px-3 py-2.5 bg-[#080808] border border-[#2a2a2a] font-mono-tech text-xs focus:outline-none focus:border-[#5487f5]" />
                  </div>
                  <div>
                    <label class="block font-mono-tech text-[10px] text-[#92928f] mb-1">KOTA</label>
                    <input id="ac-kota" type="text" placeholder="Bandung"
                      class="w-full px-3 py-2.5 bg-[#080808] border border-[#2a2a2a] text-xs focus:outline-none focus:border-[#5487f5]" />
                  </div>
                  <div class="sm:col-span-2">
                    <div class="flex items-center justify-between mb-1">
                      <label class="block font-mono-tech text-[10px] text-[#92928f]">ALAMAT VENUE</label>
                      <span id="ac-geo-status" class="font-mono-tech text-[10px] text-[#59bf83]"></span>
                    </div>
                    <div class="flex gap-2">
                      <input id="ac-venue" type="text" placeholder="Eldorado Dome, Jl. Dr. Setiabudi"
                        onkeydown="if(event.key==='Enter'){event.preventDefault();geocodeVenueAddress();}"
                        class="flex-1 px-3 py-2.5 bg-[#080808] border border-[#2a2a2a] text-xs focus:outline-none focus:border-[#5487f5]" />
                      <button type="button" onclick="geocodeVenueAddress()"
                        class="px-3.5 py-2.5 border border-[#5487f5] text-[#5487f5] hover:bg-[#5487f5] hover:text-[#080808] font-mono-tech text-[10px] uppercase shrink-0 ease-out-expo">
                        Cari di Peta
                      </button>
                    </div>
                  </div>
                </div>

                <!-- MAP PICKER -->
                <div class="space-y-2">
                  <div class="flex items-center justify-between">
                    <label class="font-mono-tech text-[10px] uppercase text-[#59bf83]">PILIH LOKASI VENUE DI PETA (KLIK
                      PETA)</label>
                    <span id="ac-coords-preview" class="font-mono-tech text-[11px] text-[#a6a6a3]">-6.9175,
                      107.6191</span>
                  </div>
                  <div id="admin-picker-map" class="w-full h-[220px] border border-[#2a2a2a] z-10"></div>
                  <input type="hidden" id="ac-lat" value="-6.9175" />
                  <input type="hidden" id="ac-lon" value="107.6191" />
                </div>

                <div id="adm-concert-msg" class="font-mono-tech text-xs min-h-[16px]"></div>
                <button onclick="submitAdminConcert()"
                  class="w-full py-3.5 bg-[#5487f5] text-[#080808] font-mono-tech text-xs uppercase tracking-widest font-bold hover:bg-[#f5f3ee] ease-out-expo">
                  Simpan Konser &rarr;
                </button>
              </div>

              <div class="lg:col-span-6 space-y-4">
                <div class="font-mono-tech text-xs uppercase text-[#92928f]">DAFTAR KONSER</div>
                <div id="admin-concert-list" class="space-y-3"></div>
              </div>
            </div>

            <!-- ADMIN TAB 2: KELOLA TIKET (AUTO-ID + EDIT/DELETE) -->
            <div id="admin-tab-tickets" class="hidden grid-cols-1 lg:grid-cols-12 gap-8">
              <div class="lg:col-span-5 border border-[#232323] bg-[#101010] p-6 space-y-4">
                <div class="flex items-center justify-between border-b border-[#232323] pb-3">
                  <h2 id="at-form-title" class="font-display text-2xl text-[#ea4c9b]">TAMBAH TIKET KONSER</h2>
                  <button id="at-cancel-edit" onclick="resetTicketForm()"
                    class="hidden font-mono-tech text-[11px] px-2.5 py-1 border border-[#3a3a3a] text-[#a6a6a3]">BATAL
                    EDIT</button>
                </div>
                <input type="hidden" id="at-id" value="" />
                <div class="font-mono-tech text-[11px] text-[#59bf83]">ID Tiket otomatis (VIP-xxx / FES-xxx).</div>

                <div>
                  <label class="block font-mono-tech text-[10px] text-[#92928f] mb-1">PILIH KONSER</label>
                  <select id="at-konser" onchange="renderAdminTickets()"
                    class="w-full px-3 py-2.5 bg-[#080808] border border-[#2a2a2a] text-xs"></select>
                </div>
                <div class="grid grid-cols-2 gap-3">
                  <div>
                    <label class="block font-mono-tech text-[10px] text-[#92928f] mb-1">KATEGORI</label>
                    <select id="at-kategori" onchange="toggleTicketCategoryFields()"
                      class="w-full px-3 py-2.5 bg-[#080808] border border-[#2a2a2a] font-mono-tech text-xs">
                      <option value="FESTIVAL">FESTIVAL</option>
                      <option value="VIP">VIP</option>
                    </select>
                  </div>
                  <div>
                    <label class="block font-mono-tech text-[10px] text-[#92928f] mb-1">HARGA (RP)</label>
                    <input id="at-harga" type="number" value="500000"
                      class="w-full px-3 py-2.5 bg-[#080808] border border-[#2a2a2a] font-mono-tech text-xs" />
                  </div>
                </div>
                <div class="grid grid-cols-2 gap-3">
                  <div>
                    <label class="block font-mono-tech text-[10px] text-[#92928f] mb-1">KUOTA MAKSIMAL</label>
                    <input id="at-kuota" type="number" value="100"
                      class="w-full px-3 py-2.5 bg-[#080808] border border-[#2a2a2a] font-mono-tech text-xs" />
                  </div>
                  <div id="at-fest-field">
                    <label class="block font-mono-tech text-[10px] text-[#92928f] mb-1">GATE MASUK</label>
                    <input id="at-gate" type="text" placeholder="Gate 1"
                      class="w-full px-3 py-2.5 bg-[#080808] border border-[#2a2a2a] text-xs" />
                  </div>
                </div>
                <div id="at-vip-fields" class="hidden grid grid-cols-2 gap-3">
                  <div>
                    <label class="block font-mono-tech text-[10px] text-[#92928f] mb-1">BLOK / NOMOR KURSI</label>
                    <input id="at-kursi" type="text" placeholder="Blok V1-V40"
                      class="w-full px-3 py-2.5 bg-[#080808] border border-[#2a2a2a] text-xs" />
                  </div>
                  <div class="flex items-end pb-2">
                    <label class="flex items-center gap-2 font-mono-tech text-xs cursor-pointer">
                      <input id="at-backstage" type="checkbox" checked class="accent-[#ea4c9b]" /> Akses Backstage
                    </label>
                  </div>
                </div>

                <div id="adm-ticket-msg" class="font-mono-tech text-xs min-h-[16px]"></div>
                <button onclick="submitAdminTicket()"
                  class="w-full py-3.5 bg-[#ea4c9b] text-[#080808] font-mono-tech text-xs uppercase tracking-widest font-bold hover:bg-[#f5f3ee] ease-out-expo">
                  Simpan Tiket &rarr;
                </button>
              </div>

              <div class="lg:col-span-7 space-y-4">
                <div class="font-mono-tech text-xs uppercase text-[#92928f]">DAFTAR TIKET KONSER TERPILIH</div>
                <div id="admin-ticket-list" class="space-y-3"></div>
              </div>
            </div>

            <!-- ADMIN TAB 3: KELOLA PROMO -->
            <div id="admin-tab-promos" class="hidden grid-cols-1 lg:grid-cols-12 gap-8">
              <div class="lg:col-span-5 border border-[#232323] bg-[#101010] p-6 space-y-4">
                <div class="flex items-center justify-between border-b border-[#232323] pb-3">
                  <h2 id="ap-form-title" class="font-display text-2xl text-[#ffb547]">BUAT PROMO BARU</h2>
                  <button id="ap-cancel-edit" onclick="resetPromoForm()"
                    class="hidden font-mono-tech text-[11px] px-2.5 py-1 border border-[#3a3a3a] text-[#a6a6a3]">BATAL
                    EDIT</button>
                </div>
                <input type="hidden" id="ap-is-edit" value="" />
                <div class="grid grid-cols-2 gap-3">
                  <div>
                    <label class="block font-mono-tech text-[10px] text-[#92928f] mb-1">KODE PROMO</label>
                    <input id="ap-kode" type="text" placeholder="PROMO20"
                      class="w-full px-3 py-2.5 bg-[#080808] border border-[#2a2a2a] font-mono-tech text-xs uppercase" />
                  </div>
                  <div>
                    <label class="block font-mono-tech text-[10px] text-[#92928f] mb-1">JENIS DISKON</label>
                    <select id="ap-jenis"
                      class="w-full px-3 py-2.5 bg-[#080808] border border-[#2a2a2a] font-mono-tech text-xs">
                      <option value="POTONGAN_TETAP">Potongan Tetap (Rp)</option>
                      <option value="EARLY_BIRD">Early Bird (Persen, mis 0.2)</option>
                    </select>
                  </div>
                </div>
                <div>
                  <label class="block font-mono-tech text-[10px] text-[#92928f] mb-1">DESKRIPSI</label>
                  <input id="ap-desc" type="text" placeholder="Potongan Rp 50.000 Semua Konser"
                    class="w-full px-3 py-2.5 bg-[#080808] border border-[#2a2a2a] text-xs" />
                </div>
                <div class="grid grid-cols-2 gap-3">
                  <div>
                    <label class="block font-mono-tech text-[10px] text-[#92928f] mb-1">TARGET KONSER</label>
                    <select id="ap-konser"
                      class="w-full px-3 py-2.5 bg-[#080808] border border-[#2a2a2a] text-xs"></select>
                  </div>
                  <div>
                    <label class="block font-mono-tech text-[10px] text-[#92928f] mb-1">NILAI (0.20 / 50000)</label>
                    <input id="ap-nilai" type="number" step="any" value="50000"
                      class="w-full px-3 py-2.5 bg-[#080808] border border-[#2a2a2a] font-mono-tech text-xs" />
                  </div>
                </div>
                <div class="grid grid-cols-3 gap-2">
                  <div>
                    <label class="block font-mono-tech text-[10px] text-[#92928f] mb-1">MAX KUOTA</label>
                    <input id="ap-max" type="number" value="50"
                      class="w-full px-3 py-2 bg-[#080808] border border-[#2a2a2a] font-mono-tech text-xs" />
                  </div>
                  <div>
                    <label class="block font-mono-tech text-[10px] text-[#92928f] mb-1">MULAI</label>
                    <input id="ap-mulai" type="date" value="2026-11-01" onclick="this.showPicker && this.showPicker()"
                      class="w-full px-2 py-2 bg-[#080808] border border-[#2a2a2a] font-mono-tech text-xs" />
                  </div>
                  <div>
                    <label class="block font-mono-tech text-[10px] text-[#92928f] mb-1">SELESAI</label>
                    <input id="ap-selesai" type="date" value="2027-02-28" onclick="this.showPicker && this.showPicker()"
                      class="w-full px-2 py-2 bg-[#080808] border border-[#2a2a2a] font-mono-tech text-xs" />
                  </div>
                </div>
                <div id="adm-promo-msg" class="font-mono-tech text-xs min-h-[16px]"></div>
                <button onclick="submitAdminPromo()"
                  class="w-full py-3.5 bg-[#ffb547] text-[#080808] font-mono-tech text-xs uppercase tracking-widest font-bold hover:bg-[#f5f3ee] ease-out-expo">
                  Simpan Promo &rarr;
                </button>
              </div>

              <div class="lg:col-span-7 space-y-4">
                <div class="font-mono-tech text-xs uppercase text-[#92928f]">DAFTAR PROMO AKTIF</div>
                <div id="admin-promo-list" class="space-y-3"></div>
              </div>
            </div>

            <!-- ADMIN TAB 4: GATE CHECK-IN (CAMERA QR SCANNER + UPLOAD QR + MANUAL) -->
            <div id="admin-tab-checkin" class="hidden grid-cols-1 lg:grid-cols-12 gap-8">
              <div class="lg:col-span-6 border border-[#232323] bg-[#101010] p-6 space-y-4">
                <h2 class="font-display text-2xl text-[#59bf83] border-b border-[#232323] pb-3">SCAN QR E-TICKET
                  (KAMERA)</h2>
                <div id="qr-reader"
                  class="w-full bg-[#080808] border border-[#2a2a2a] min-h-[240px] flex items-center justify-center font-mono-tech text-xs text-[#92928f]">
                  Klik tombol di bawah untuk mengaktifkan kamera scanner QR.
                </div>
                <div class="flex flex-wrap gap-2">
                  <button id="btn-start-scan" onclick="startQrScanner()"
                    class="flex-1 py-3 bg-[#59bf83] text-[#080808] font-mono-tech text-xs uppercase font-bold">Start
                    Camera
                    Scanner</button>
                  <button id="btn-stop-scan" onclick="stopQrScanner()"
                    class="hidden flex-1 py-3 border border-[#ea4c9b] text-[#ea4c9b] font-mono-tech text-xs uppercase font-bold">Stop
                    Camera</button>
                  <label
                    class="py-3 px-4 border border-[#3a3a3a] text-[#f5f3ee] font-mono-tech text-xs uppercase cursor-pointer hover:border-[#f5f3ee]">
                    Upload QR
                    <input type="file" accept="image/*" onchange="scanQrFile(this)" class="hidden" />
                  </label>
                </div>
              </div>

              <div
                class="lg:col-span-6 border border-[#232323] bg-[#101010] p-6 space-y-4 flex flex-col justify-between">
                <div class="space-y-4">
                  <h2 class="font-display text-2xl border-b border-[#232323] pb-3">VALIDASI MANUAL / HASIL SCAN</h2>
                  <p class="font-mono-tech text-xs text-[#a6a6a3]">Hasil scan kamera atau upload gambar QR otomatis
                    mengisi
                    kolom ini untuk memvalidasi tiket.</p>
                  <div class="flex gap-2">
                    <input id="adm-eticket" type="text" placeholder="ETK-XXXXXXXX"
                      class="flex-1 px-3.5 py-3 bg-[#080808] border border-[#3a3a3a] font-mono-tech text-sm uppercase focus:outline-none focus:border-[#59bf83]" />
                    <button onclick="submitCheckIn()"
                      class="px-5 bg-[#f5f3ee] text-[#080808] font-mono-tech text-xs uppercase font-bold hover:bg-[#59bf83]">Validasi</button>
                  </div>
                  <div id="adm-checkin-msg"
                    class="p-4 border border-[#232323] bg-[#080808] font-mono-tech text-xs min-h-[56px] text-[#92928f]">
                    Menunggu scan atau input kode E-Ticket...
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
