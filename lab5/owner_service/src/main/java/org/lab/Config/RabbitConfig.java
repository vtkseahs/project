package org.lab.Config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableRabbit
public class RabbitConfig {

    public static final String EXCHANGE_NAME = "owner.exchange";

    public static final String QUEUE_GET    = "owner.get";
    public static final String QUEUE_CREATE = "owner.create";
    public static final String QUEUE_UPDATE = "owner.update";
    public static final String QUEUE_DELETE = "owner.delete";
    public static final String QUEUE_LIST   = "owner.list";

    @Bean
    public TopicExchange ownerExchange() {
        return ExchangeBuilder.topicExchange(EXCHANGE_NAME).durable(true).build();
    }

    @Bean public Queue getQueue()    { return QueueBuilder.durable(QUEUE_GET).build(); }
    @Bean public Queue createQueue() { return QueueBuilder.durable(QUEUE_CREATE).build(); }
    @Bean public Queue updateQueue() { return QueueBuilder.durable(QUEUE_UPDATE).build(); }
    @Bean public Queue deleteQueue() { return QueueBuilder.durable(QUEUE_DELETE).build(); }
    @Bean public Queue listQueue()   { return QueueBuilder.durable(QUEUE_LIST).build(); }

    @Bean public Binding bindingGet(Queue getQueue, TopicExchange exchange) {
        return BindingBuilder.bind(getQueue).to(exchange).with(QUEUE_GET);
    }

    @Bean public Binding bindingCreate(Queue createQueue, TopicExchange exchange) {
        return BindingBuilder.bind(createQueue).to(exchange).with(QUEUE_CREATE);
    }

    @Bean public Binding bindingUpdate(Queue updateQueue, TopicExchange exchange) {
        return BindingBuilder.bind(updateQueue).to(exchange).with(QUEUE_UPDATE);
    }

    @Bean public Binding bindingDelete(Queue deleteQueue, TopicExchange exchange) {
        return BindingBuilder.bind(deleteQueue).to(exchange).with(QUEUE_DELETE);
    }

    @Bean public Binding bindingList(Queue listQueue, TopicExchange exchange) {
        return BindingBuilder.bind(listQueue).to(exchange).with(QUEUE_LIST);
    }

    @Bean
    public Jackson2JsonMessageConverter messageConverter() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        return new Jackson2JsonMessageConverter(mapper);
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        var template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter());
        template.setExchange(EXCHANGE_NAME);
        return template;
    }

    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(ConnectionFactory connectionFactory) {
        var factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(messageConverter());
        return factory;
    }
}
