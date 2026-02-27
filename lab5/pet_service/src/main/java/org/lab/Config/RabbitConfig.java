package org.lab.Config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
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

    public static final String EXCHANGE_NAME     = "pet.exchange";

    public static final String QUEUE_GET         = "pet.get";
    public static final String QUEUE_CREATE      = "pet.create";
    public static final String QUEUE_UPDATE      = "pet.update";
    public static final String QUEUE_DELETE      = "pet.delete";
    public static final String QUEUE_LIST        = "pet.list";
    public static final String QUEUE_ADD_FRIEND  = "pet.addFriend";

    @Bean
    public TopicExchange petExchange() {
        return new TopicExchange(EXCHANGE_NAME);
    }

    @Bean public Queue getQueue()         { return new Queue(QUEUE_GET); }
    @Bean public Queue createQueue()      { return new Queue(QUEUE_CREATE); }
    @Bean public Queue updateQueue()      { return new Queue(QUEUE_UPDATE); }
    @Bean public Queue deleteQueue()      { return new Queue(QUEUE_DELETE); }
    @Bean public Queue listQueue()        { return new Queue(QUEUE_LIST); }
    @Bean public Queue addFriendQueue()   { return new Queue(QUEUE_ADD_FRIEND); }

    @Bean public Binding bindingGet(Queue getQueue, TopicExchange ex) {
        return BindingBuilder.bind(getQueue).to(ex).with(QUEUE_GET);
    }
    @Bean public Binding bindingCreate(Queue createQueue, TopicExchange ex) {
        return BindingBuilder.bind(createQueue).to(ex).with(QUEUE_CREATE);
    }
    @Bean public Binding bindingUpdate(Queue updateQueue, TopicExchange ex) {
        return BindingBuilder.bind(updateQueue).to(ex).with(QUEUE_UPDATE);
    }
    @Bean public Binding bindingDelete(Queue deleteQueue, TopicExchange ex) {
        return BindingBuilder.bind(deleteQueue).to(ex).with(QUEUE_DELETE);
    }
    @Bean public Binding bindingList(Queue listQueue, TopicExchange ex) {
        return BindingBuilder.bind(listQueue).to(ex).with(QUEUE_LIST);
    }
    @Bean public Binding bindingAddFriend(Queue addFriendQueue, TopicExchange ex) {
        return BindingBuilder.bind(addFriendQueue).to(ex).with(QUEUE_ADD_FRIEND);
    }

    @Bean
    public Jackson2JsonMessageConverter messageConverter() {
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        return new Jackson2JsonMessageConverter(objectMapper);
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory cf) {
        RabbitTemplate template = new RabbitTemplate(cf);
        template.setMessageConverter(messageConverter());
        template.setExchange(EXCHANGE_NAME);
        return template;
    }

    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
            ConnectionFactory cf) {
        SimpleRabbitListenerContainerFactory factory =
                new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(cf);
        factory.setMessageConverter(messageConverter());
        return factory;
    }
}