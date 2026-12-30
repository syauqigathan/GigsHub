<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isELIgnored="true" %>
        <!-- LOGOUT CONFIRMATION MODAL -->
        <div id="logout-modal" data-lenis-prevent
          class="hidden fixed inset-0 z-[60] bg-black/80 backdrop-blur-md flex items-center justify-center p-4">
          <div onclick="closeLogoutModal()" class="absolute inset-0"></div>
          <div class="relative w-full max-w-sm bg-[#101010] border border-[#2a2a2a] p-6 space-y-5">
            <div class="border-b border-[#232323] pb-3">
              <div class="font-mono-tech text-[10px] uppercase tracking-[0.2em] text-[#ea4c9b]">CONFIRMATION</div>
              <h3 class="font-display text-2xl mt-1">SIGN OUT?</h3>
            </div>
            <p id="logout-msg" class="font-mono-tech text-xs text-[#a6a6a3] leading-relaxed">
              Are you sure you want to log out from GigsHub?
            </p>
            <div class="grid grid-cols-2 gap-3">
              <button onclick="closeLogoutModal()"
                class="py-3 border border-[#3a3a3a] font-mono-tech text-xs uppercase hover:border-[#f5f3ee]">Cancel</button>
              <button onclick="confirmLogout()"
                class="py-3 bg-[#ea4c9b] text-[#080808] font-mono-tech text-xs uppercase font-bold hover:bg-[#f5f3ee]">Yes,
                Log Out</button>
            </div>
          </div>
        </div>

        <!-- SLEEK EDITORIAL SIGN IN / REGISTER MODAL -->
        <div id="auth-modal" data-lenis-prevent
          class="hidden fixed inset-0 z-50 bg-black/80 backdrop-blur-md flex items-center justify-center p-4">
          <div onclick="closeAuthModal()" class="absolute inset-0"></div>
          <div data-lenis-prevent
            class="auth-card relative w-full max-w-2xl bg-[#0e0e0e] border border-[#2a2a2a] grid grid-cols-1 md:grid-cols-12 overflow-hidden max-h-[90vh] overflow-y-auto">
            <div
              class="hidden md:flex md:col-span-5 bg-[#f5f3ee] text-[#080808] p-7 flex-col justify-center border-r border-[#232323]">
              <div>
                <span
                  class="inline-flex items-center justify-center w-10 h-10 border-2 border-[#080808] font-display text-2xl mb-6">G</span>
                <div class="font-mono-tech text-[10px] uppercase tracking-[0.2em] text-[#5a5a57] mb-2">GIGSHUB ACCESS
                  PASS
                </div>
                <h3 id="auth-side-title" class="font-display text-4xl leading-none">STEP INTO<br />THE STAGE.</h3>
              </div>
            </div>

            <div class="md:col-span-7 p-6 sm:p-8 flex flex-col justify-between">
              <div>
                <div class="flex items-center justify-between mb-6">
                  <div class="flex border border-[#2a2a2a] bg-[#080808]">
                    <button id="tab-login" onclick="switchAuthTab('login')"
                      class="px-4 py-2 font-mono-tech text-xs uppercase tracking-wider bg-[#f5f3ee] text-[#080808] ease-out-expo">Sign
                      In</button>
                    <button id="tab-register" onclick="switchAuthTab('register')"
                      class="px-4 py-2 font-mono-tech text-xs uppercase tracking-wider text-[#92928f] hover:text-[#f5f3ee] ease-out-expo">Register</button>
                  </div>
                  <button onclick="closeAuthModal()"
                    class="font-mono-tech text-xs px-2.5 py-1.5 border border-[#2a2a2a] text-[#92928f] hover:text-[#f5f3ee] hover:border-[#f5f3ee]">ESC</button>
                </div>

                <!-- LOGIN -->
                <div id="form-login" class="space-y-4">
                  <div>
                    <label
                      class="block font-mono-tech text-[10px] uppercase tracking-[0.18em] text-[#92928f] mb-1.5">EMAIL
                      ADDRESS</label>
                    <input id="login-email" type="email" placeholder="nama@email.com"
                      class="w-full px-3.5 py-3 bg-[#080808] border border-[#2a2a2a] text-sm text-[#f5f3ee] placeholder-[#5a5a57] focus:outline-none focus:border-[#5487f5]" />
                  </div>
                  <div>
                    <div class="flex items-center justify-between mb-1.5">
                      <label
                        class="block font-mono-tech text-[10px] uppercase tracking-[0.18em] text-[#92928f]">PASSWORD</label>
                      <button type="button" onclick="switchAuthTab('forgot')"
                        class="font-mono-tech text-[10px] uppercase tracking-wider text-[#5487f5] hover:text-[#f5f3ee] hover:underline">Forgot
                        Password?</button>
                    </div>
                    <div class="relative">
                      <input id="login-pass" type="password" placeholder="Masukkan password"
                        class="w-full px-3.5 py-3 pr-16 bg-[#080808] border border-[#2a2a2a] text-sm text-[#f5f3ee] placeholder-[#5a5a57] focus:outline-none focus:border-[#5487f5]" />
                      <button type="button" onclick="togglePass('login-pass', this)"
                        class="absolute right-2 top-1/2 -translate-y-1/2 font-mono-tech text-[10px] px-2 py-1 text-[#92928f] hover:text-[#f5f3ee]">SHOW</button>
                    </div>
                  </div>
                  <div id="auth-feedback" class="font-mono-tech text-xs min-h-[18px]"></div>
                  <button onclick="submitLogin()"
                    class="w-full py-3.5 bg-[#f5f3ee] text-[#080808] font-mono-tech text-xs uppercase tracking-[0.2em] font-bold hover:bg-[#5487f5] ease-out-expo">
                    Sign In to GigsHub &rarr;
                  </button>
                </div>

                <!-- FORGOT PASSWORD -->
                <div id="form-forgot" class="hidden space-y-4">
                  <div id="forgot-step-1" class="space-y-4">
                    <div>
                      <label
                        class="block font-mono-tech text-[10px] uppercase tracking-[0.18em] text-[#92928f] mb-1.5">EMAIL
                        TERDAFTAR</label>
                      <input id="forgot-email" type="email" placeholder="nama@email.com"
                        class="w-full px-3.5 py-3 bg-[#080808] border border-[#2a2a2a] text-sm text-[#f5f3ee] placeholder-[#5a5a57] focus:outline-none focus:border-[#5487f5]" />
                    </div>
                    <div id="forgot-feedback" class="font-mono-tech text-xs min-h-[18px]"></div>
                    <div id="forgot-register-cta" class="hidden">
                      <button type="button" onclick="goRegisterFromForgot()"
                        class="w-full py-2.5 border border-[#59bf83] text-[#59bf83] font-mono-tech text-xs uppercase tracking-wider hover:bg-[#59bf83] hover:text-[#080808] ease-out-expo">
                        Belum Punya Akun? Daftar Sekarang &rarr;
                      </button>
                    </div>
                    <button type="button" onclick="submitForgotRequest()"
                      class="w-full py-3.5 bg-[#5487f5] text-[#080808] font-mono-tech text-xs uppercase tracking-[0.2em] font-bold hover:bg-[#f5f3ee] ease-out-expo">
                      Kirim Kode Reset &rarr;
                    </button>
                  </div>

                  <div id="forgot-step-2" class="hidden space-y-3.5">
                    <div id="forgot-otp-banner"
                      class="p-3 border border-[#59bf83]/60 bg-[#59bf83]/10 font-mono-tech text-[11px] text-[#59bf83]">
                    </div>
                    <div>
                      <label
                        class="block font-mono-tech text-[10px] uppercase tracking-[0.18em] text-[#92928f] mb-1">KODE
                        OTP (6 DIGIT)</label>
                      <input id="forgot-otp" type="text" maxlength="6" placeholder="123456"
                        class="w-full px-3.5 py-2.5 bg-[#080808] border border-[#2a2a2a] font-mono-tech text-sm tracking-[0.3em] text-[#f5f3ee] focus:outline-none focus:border-[#59bf83]" />
                    </div>
                    <div>
                      <label
                        class="block font-mono-tech text-[10px] uppercase tracking-[0.18em] text-[#92928f] mb-1">PASSWORD
                        BARU</label>
                      <div class="relative">
                        <input id="forgot-newpass" type="password" placeholder="Minimal 6 karakter"
                          class="w-full px-3.5 py-2.5 pr-16 bg-[#080808] border border-[#2a2a2a] text-sm text-[#f5f3ee] focus:outline-none focus:border-[#59bf83]" />
                        <button type="button" onclick="togglePass('forgot-newpass', this)"
                          class="absolute right-2 top-1/2 -translate-y-1/2 font-mono-tech text-[10px] px-2 py-1 text-[#92928f] hover:text-[#f5f3ee]">SHOW</button>
                      </div>
                    </div>
                    <div>
                      <label
                        class="block font-mono-tech text-[10px] uppercase tracking-[0.18em] text-[#92928f] mb-1">KONFIRMASI
                        PASSWORD BARU</label>
                      <input id="forgot-confirmpass" type="password" placeholder="Ulangi password baru"
                        class="w-full px-3.5 py-2.5 bg-[#080808] border border-[#2a2a2a] text-sm text-[#f5f3ee] focus:outline-none focus:border-[#59bf83]" />
                    </div>
                    <div id="forgot-reset-feedback" class="font-mono-tech text-xs min-h-[16px]"></div>
                    <button type="button" onclick="submitForgotReset()"
                      class="w-full py-3.5 bg-[#59bf83] text-[#080808] font-mono-tech text-xs uppercase tracking-[0.2em] font-bold hover:bg-[#f5f3ee] ease-out-expo">
                      Simpan Password Baru &rarr;
                    </button>
                  </div>

                  <button type="button" onclick="switchAuthTab('login')"
                    class="w-full py-2 font-mono-tech text-[11px] uppercase tracking-wider text-[#92928f] hover:text-[#f5f3ee]">
                    &larr; Kembali ke Sign In
                  </button>
                </div>

                <!-- REGISTER -->
                <div id="form-register" class="hidden space-y-3.5">
                  <div class="grid grid-cols-2 gap-2">
                    <button type="button" id="role-pembeli" onclick="setRegRole('PEMBELI')"
                      class="py-2 font-mono-tech text-[11px] uppercase border border-[#59bf83] bg-[#59bf83]/15 text-[#59bf83]">Pembeli</button>
                    <button type="button" id="role-admin" onclick="setRegRole('ADMIN')"
                      class="py-2 font-mono-tech text-[11px] uppercase border border-[#2a2a2a] text-[#92928f]">Admin</button>
                  </div>
                  <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
                    <div>
                      <label
                        class="block font-mono-tech text-[10px] uppercase tracking-[0.15em] text-[#92928f] mb-1">NAMA
                        LENGKAP</label>
                      <input id="reg-nama" type="text" placeholder="Syauqi Gathan"
                        class="w-full px-3 py-2.5 bg-[#080808] border border-[#2a2a2a] text-xs focus:outline-none focus:border-[#59bf83]" />
                    </div>
                    <div>
                      <label
                        class="block font-mono-tech text-[10px] uppercase tracking-[0.15em] text-[#92928f] mb-1">EMAIL</label>
                      <input id="reg-email" type="email" placeholder="nama@email.com"
                        class="w-full px-3 py-2.5 bg-[#080808] border border-[#2a2a2a] text-xs focus:outline-none focus:border-[#59bf83]" />
                    </div>
                  </div>
                  <div>
                    <label
                      class="block font-mono-tech text-[10px] uppercase tracking-[0.15em] text-[#92928f] mb-1">PASSWORD</label>
                    <input id="reg-pass" type="password" placeholder="Minimal 6 karakter"
                      class="w-full px-3 py-2.5 bg-[#080808] border border-[#2a2a2a] text-xs focus:outline-none focus:border-[#59bf83]" />
                  </div>
                  <div id="reg-pembeli-fields" class="space-y-2.5">
                    <div class="flex items-center justify-between">
                      <label class="font-mono-tech text-[10px] uppercase tracking-[0.15em] text-[#92928f]">DOMISILI
                        &amp;
                        KOORDINAT</label>
                      <button type="button" onclick="fillRealGps()"
                        class="font-mono-tech text-[10px] text-[#59bf83] hover:underline">&#9678; Auto-Fill GPS</button>
                    </div>
                    <div class="grid grid-cols-3 gap-2">
                      <input id="reg-kota" type="text" value="Bandung" placeholder="Kota"
                        class="px-3 py-2 bg-[#080808] border border-[#2a2a2a] text-xs focus:outline-none focus:border-[#59bf83]" />
                      <input id="reg-lat" type="text" value="-6.9175" placeholder="Lat"
                        class="px-3 py-2 bg-[#080808] border border-[#2a2a2a] font-mono-tech text-xs focus:outline-none focus:border-[#59bf83]" />
                      <input id="reg-lon" type="text" value="107.6191" placeholder="Lon"
                        class="px-3 py-2 bg-[#080808] border border-[#2a2a2a] font-mono-tech text-xs focus:outline-none focus:border-[#59bf83]" />
                    </div>
                  </div>
                  <div id="reg-admin-fields" class="hidden">
                    <label class="block font-mono-tech text-[10px] uppercase tracking-[0.15em] text-[#92928f] mb-1">KODE
                      AKSES
                      ADMIN</label>
                    <input id="reg-kode" type="text" placeholder="ADM-999"
                      class="w-full px-3 py-2.5 bg-[#080808] border border-[#2a2a2a] font-mono-tech text-xs focus:outline-none focus:border-[#ea4c9b]" />
                  </div>
                  <div id="reg-feedback" class="font-mono-tech text-xs min-h-[16px]"></div>
                  <button onclick="submitRegister()"
                    class="w-full py-3.5 bg-[#59bf83] text-[#080808] font-mono-tech text-xs uppercase tracking-[0.2em] font-bold hover:bg-[#f5f3ee] ease-out-expo">
                    Create Account &rarr;
                  </button>
                </div>
              </div>
            </div>
          </div>
        </div>

