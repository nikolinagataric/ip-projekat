package ba.prakse.faculty.web;

import ba.prakse.faculty.api.BackendException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

// Ovdje prikazujem formu i šaljem zahtjev za otvaranje kompanijskog naloga.
@WebServlet("/companies/new")
public class CompanyNewServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        request.setAttribute("active", true);
        Support.view(request, response, "company-new");
    }
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        if (!Support.valid(request)) { response.sendError(HttpServletResponse.SC_FORBIDDEN); return; }
        String companyName = text(request, "companyName");
        String username = text(request, "username");
        String password = request.getParameter("password");
        boolean active = "true".equals(request.getParameter("active"));
        if (companyName.isBlank() || companyName.length() > 200 || username.isBlank() || username.length() > 100 || password == null || password.length() < 8 || password.getBytes(StandardCharsets.UTF_8).length > 72) { showError(request, response, companyName, username, active, "Neispravni podaci kompanije."); return; }
        try { Map<String,Object> body=new LinkedHashMap<>();body.put("companyName",companyName);body.put("username",username);body.put("password",password);body.put("active",active);Support.api(getServletContext()).createCompany(request.getSession(),body);response.sendRedirect(request.getContextPath()+"/companies?notice=created"); }
        catch (BackendException exception) { if(exception.getStatusCode()==401||exception.getStatusCode()==403){request.getSession().invalidate();response.sendRedirect(request.getContextPath()+"/login?notice=expired");}else if(exception.getStatusCode()==400||exception.getStatusCode()==409)showError(request,response,companyName,username,active,exception.getMessage());else response.sendError(503,"Backend trenutno nije dostupan."); }
        catch (Exception exception) { response.sendError(503,"Backend trenutno nije dostupan."); }
    }
    private String text(HttpServletRequest request,String name){String value=request.getParameter(name);return value==null?"":value.trim();}
    private void showError(HttpServletRequest request,HttpServletResponse response,String companyName,String username,boolean active,String error)throws IOException,ServletException{request.setAttribute("companyName",companyName);request.setAttribute("username",username);request.setAttribute("active",active);request.setAttribute("error",error);Support.view(request,response,"company-new");}
}
