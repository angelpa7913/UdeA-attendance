package com.attendance.identity.infrastructure.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.attendance.shared.config.AttendanceProperties;

@Controller
public class HomeController {

    private static final String HOME_VIEW = "index";
    private static final String LOGIN_ERROR = "loginError";
    private static final String ALLOWED_DOMAINS = "allowedDomains";

    private final AttendanceProperties properties;

    public HomeController(AttendanceProperties properties) {
        this.properties = properties;
    }

    @GetMapping("/")
    public String home(@RequestParam(name = LOGIN_ERROR, required = false) String loginError, Model model) {
        model.addAttribute(ALLOWED_DOMAINS, properties.allowedEmailDomains());
        if (loginError != null) {
            model.addAttribute(LOGIN_ERROR, loginError);
        }
        return HOME_VIEW;
    }
}
