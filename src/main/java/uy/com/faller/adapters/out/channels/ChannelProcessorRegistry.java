package uy.com.faller.adapters.out.channels;

import org.springframework.stereotype.Component;
import uy.com.faller.domain.model.Channel;
import uy.com.faller.ports.out.ChannelProcessorResolverPort;
import uy.com.faller.ports.out.NotificationChannelProcessorPort;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Adaptador de salida: registro de procesadores de canal indexados por {@link Channel}.
 */
@Component
public class ChannelProcessorRegistry implements ChannelProcessorResolverPort {

    private final Map<Channel, NotificationChannelProcessorPort> processors;

    public ChannelProcessorRegistry(List<NotificationChannelProcessorPort> processorList) {
        this.processors = processorList.stream()
                .collect(Collectors.toUnmodifiableMap(
                        NotificationChannelProcessorPort::supportedChannel,
                        Function.identity(),
                        (existing, duplicate) -> {
                            throw new IllegalStateException(
                                    "Procesador duplicado para el canal: " + existing.supportedChannel());
                        }
                ));
    }

    @Override
    public NotificationChannelProcessorPort resolve(Channel channel) {
        NotificationChannelProcessorPort processor = processors.get(channel);
        if (processor == null) {
            throw new UnsupportedOperationException("Canal de despacho no soportado: " + channel);
        }
        return processor;
    }
}
