package com.agroalert.sie.excepcion;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(AccesoDenegadoException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ModelAndView manejarAccesoDenegado(AccesoDenegadoException ex) {
        log.warn("Acceso denegado: {}", ex.getMessage());
        ModelAndView mav = new ModelAndView("error/403");
        mav.setStatus(HttpStatus.FORBIDDEN);
        mav.addObject("codigo", 403);
        mav.addObject("titulo", "Acceso Denegado");
        mav.addObject("mensaje", ex.getMessage());
        return mav;
    }

    @ExceptionHandler(RecursoNoEncontradoException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ModelAndView manejarRecursoNoEncontrado(RecursoNoEncontradoException ex) {
        log.warn("Recurso no encontrado: {}", ex.getMessage());
        ModelAndView mav = new ModelAndView("error/404");
        mav.setStatus(HttpStatus.NOT_FOUND);
        mav.addObject("codigo", 404);
        mav.addObject("titulo", "Recurso No Encontrado");
        mav.addObject("mensaje", ex.getMessage());
        return mav;
    }

    @ExceptionHandler(NoResourceFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ModelAndView manejarNoResourceFound(NoResourceFoundException ex) {
        log.debug("Recurso web no encontrado: {}", ex.getMessage());
        ModelAndView mav = new ModelAndView("error/404");
        mav.setStatus(HttpStatus.NOT_FOUND);
        mav.addObject("codigo", 404);
        mav.addObject("titulo", "Recurso No Encontrado");
        mav.addObject("mensaje", "La ruta solicitada no existe.");
        return mav;
    }

    @ExceptionHandler(TransicionInvalidaException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ModelAndView manejarTransicionInvalida(TransicionInvalidaException ex) {
        log.warn("Transición inválida: {}", ex.getMessage());
        ModelAndView mav = new ModelAndView("error/400");
        mav.setStatus(HttpStatus.BAD_REQUEST);
        mav.addObject("codigo", 400);
        mav.addObject("titulo", "Transición de Estado Inválida");
        mav.addObject("mensaje", ex.getMessage());
        return mav;
    }

    @ExceptionHandler(ReglaNegocioException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ModelAndView manejarReglaNegocio(ReglaNegocioException ex) {
        log.warn("Regla de negocio no cumplida: {}", ex.getMessage());
        ModelAndView mav = new ModelAndView("error/400");
        mav.setStatus(HttpStatus.BAD_REQUEST);
        mav.addObject("codigo", 400);
        mav.addObject("titulo", "Operación No Permitida");
        mav.addObject("mensaje", ex.getMessage());
        return mav;
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ModelAndView manejarErrorGeneral(Exception ex) {
        log.error("Error no controlado: ", ex);
        ModelAndView mav = new ModelAndView("error/500");
        mav.setStatus(HttpStatus.INTERNAL_SERVER_ERROR);
        mav.addObject("codigo", 500);
        mav.addObject("titulo", "Error Interno del Servidor");
        mav.addObject("mensaje", "Ha ocurrido un error inesperado en el sistema. Por favor intente nuevamente.");
        return mav;
    }
}
