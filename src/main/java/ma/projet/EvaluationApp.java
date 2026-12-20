package ma.projet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.time.YearMonth;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class EvaluationApp {
    public static void main(String[] args) { SpringApplication.run(EvaluationApp.class, args); }

    @Bean
    ServletRegistrationBean<HttpServlet> rapport(ma.projet.classes.Commerce commerce) {
        return new ServletRegistrationBean<>(new HttpServlet() {
            @Override
            protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
                YearMonth month;
                try {
                    month = request.getParameter("mois") == null ? YearMonth.now().minusMonths(1)
                            : YearMonth.parse(request.getParameter("mois"));
                } catch (java.time.DateTimeException invalid) {
                    response.sendError(400, "Indiquez un mois au format AAAA-MM.");
                    return;
                }
                response.setContentType("text/plain;charset=UTF-8");
                response.getWriter().println("Chiffre d’affaires par catégorie : " + month);
                commerce.sales(month).forEach((category,total) -> {
                    try { response.getWriter().println(category + " : " + total.toPlainString()); }
                    catch (IOException failure) { throw new java.io.UncheckedIOException(failure); }
                });
            }
        }, "/rapports/ventes");
    }
}
