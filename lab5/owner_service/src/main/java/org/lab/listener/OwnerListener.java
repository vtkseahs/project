package org.lab.listener;

import org.lab.Config.RabbitConfig;
import org.lab.dto.OwnerDto;
import org.lab.Service.OwnerService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class OwnerListener {

    private final OwnerService ownerService;

    public OwnerListener(OwnerService ownerService) {
        this.ownerService = ownerService;
    }

    @RabbitListener(queues = RabbitConfig.QUEUE_GET)
    public OwnerDto getOwner(@Payload Long id) {
        return ownerService.getById(id);
    }

    @RabbitListener(queues = RabbitConfig.QUEUE_CREATE)
    public OwnerDto createOwner(@Payload OwnerDto dto) {
        return ownerService.mapToDto(ownerService.create(dto));
    }

    @RabbitListener(queues = RabbitConfig.QUEUE_UPDATE)
    public OwnerDto updateOwner(@Payload OwnerDto dto) {
        return ownerService.mapToDto(ownerService.update(dto));
    }

    @RabbitListener(queues = RabbitConfig.QUEUE_DELETE)
    public void deleteOwner(@Payload Long id) {
        ownerService.deleteById(id);
    }

    @RabbitListener(queues = RabbitConfig.QUEUE_LIST)
    public List<OwnerDto> listOwners() {
        return ownerService.getAll();
    }
}
