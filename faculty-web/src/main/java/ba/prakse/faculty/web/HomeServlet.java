package ba.prakse.faculty.web;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
// Odavde korisnika usmjeravam na početni prikaz fakultetskog portala.
@WebServlet("/home") public class HomeServlet extends HttpServlet { protected void doGet(HttpServletRequest request,HttpServletResponse response)throws IOException { response.sendRedirect(request.getContextPath()+(request.getSession(false)==null?"/login":"/companies")); } }
