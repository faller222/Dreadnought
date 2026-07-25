package uy.com.faller.ports.out;

import uy.com.faller.domain.model.Channel;

/**
 * Puerto de salida para resolver el procesador de despacho asociado a un {@link Channel}.
 */
public interface ChannelProcessorResolverPort {

    NotificationChannelProcessorPort resolve(Channel channel);
}
