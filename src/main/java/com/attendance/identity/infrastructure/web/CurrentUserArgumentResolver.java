package com.attendance.identity.infrastructure.web;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.lang.NonNull;
import org.springframework.lang.Nullable;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.attendance.identity.api.CurrentUser;
import com.attendance.identity.api.GetCurrentUserUseCase;

/**
 * <h2>Propósito</h2>
 * Permite que un controlador reciba el usuario autenticado como parámetro: {@code CurrentUser user}.
 *
 * <h2>Por qué existe</h2>
 * SECURITY: obtener el usuario (y responder 401 si no hay) es código de seguridad; vive en un solo
 * lugar en vez de repetirse en cada controlador. Los controladores de otros módulos solo conocen
 * {@code identity.api.CurrentUser}.
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Entrada: un parámetro de tipo {@code CurrentUser} en un método de controlador.</li>
 *   <li>Salida: el usuario de la petición, o 401 si no hay sesión. Usarlo solo en rutas protegidas
 *       (en las públicas, como la portada, se usa {@code GetCurrentUserUseCase}, que devuelve un Optional).</li>
 * </ul>
 */
@Configuration(proxyBeanMethods = false)
public class CurrentUserArgumentResolver implements HandlerMethodArgumentResolver, WebMvcConfigurer {

    private static final Logger LOG = LoggerFactory.getLogger(CurrentUserArgumentResolver.class);

    private final GetCurrentUserUseCase getCurrentUser;

    public CurrentUserArgumentResolver(GetCurrentUserUseCase getCurrentUser) {
        this.getCurrentUser = getCurrentUser;
    }

    @Override
    public void addArgumentResolvers(@NonNull List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(this);
    }

    @Override
    public boolean supportsParameter(@NonNull MethodParameter parameter) {
        return CurrentUser.class.equals(parameter.getParameterType());
    }

    // La ruta exige autenticación (SecurityConfig), así que sin usuario solo puede ser un error: 401.
    @Override
    public CurrentUser resolveArgument(@NonNull MethodParameter parameter, @Nullable ModelAndViewContainer mavContainer,
            @NonNull NativeWebRequest webRequest, @Nullable WebDataBinderFactory binderFactory) {
        return getCurrentUser.currentUser().orElseThrow(() -> {
            LOG.warn("Petición a {} sin usuario autenticado", parameter.getExecutable().getName());
            return new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        });
    }
}
