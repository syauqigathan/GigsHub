package servlet;

import java.nio.file.Paths;
import javax.servlet.ServletContext;
import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import javax.servlet.annotation.WebListener;
import util.EnvConfig;

/**
 * Listener startup Tomcat untuk memuat file .env dari WEB-INF/.env saat aplikasi web dijalankan.
 */
@WebListener
public class AppInitListener implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        ServletContext ctx = sce.getServletContext();
        String webInfEnv = ctx.getRealPath("/WEB-INF/.env");
        if (webInfEnv != null) {
            EnvConfig.loadFromPath(Paths.get(webInfEnv));
        }
        String rootEnv = ctx.getRealPath("/.env");
        if (rootEnv != null) {
            EnvConfig.loadFromPath(Paths.get(rootEnv));
        }
        System.out.println("====================================================");
        System.out.println(" GigsHub Java Web Application (Tomcat 8.5 / Servlet)");
        System.out.println(" Midtrans Mode : " + (EnvConfig.isMidtransProduction() ? "PRODUCTION" : "SANDBOX")
                + (EnvConfig.isMidtransConfigured() ? " (AKTIF)" : " (KEY BELUM DIISI di .env)"));
        System.out.println(" Email OTP     : " + (EnvConfig.isBrevoConfigured()
                ? "BREVO AKTIF (" + EnvConfig.getBrevoSenderEmail() + ")"
                : "MODE LOKAL (BREVO_API_KEY belum diisi di .env)"));
        System.out.println("====================================================");
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
    }
}
