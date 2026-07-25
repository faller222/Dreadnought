package uy.com.faller.ports.out;

import uy.com.faller.domain.model.Channel;
import uy.com.faller.domain.model.Notification;

/**
 * Puerto de salida para despachar una notificación por un canal de entrega concreto.
 */
public interface NotificationChannelProcessorPort {

    Channel supportedChannel();

    void dispatch(Notification notification);
}
