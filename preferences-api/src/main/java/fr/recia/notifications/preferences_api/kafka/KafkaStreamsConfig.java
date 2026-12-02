package fr.recia.notifications.preferences_api.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import fr.recia.notifications.model_kafka.model.UserPreferences;
import fr.recia.notifications.model_kafka_serde.model.UserPreferencesSerde;
import fr.recia.notifications.preferences_api.configuration.KafkaNotificationProperties;
import fr.recia.notifications.preferences_api.configuration.KafkaStreamProperties;
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.common.utils.Bytes;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.StreamsConfig;
import org.apache.kafka.streams.kstream.Consumed;
import org.apache.kafka.streams.kstream.GlobalKTable;
import org.apache.kafka.streams.kstream.Materialized;
import org.apache.kafka.streams.state.KeyValueStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafkaStreams;
import org.springframework.kafka.config.KafkaStreamsConfiguration;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@EnableKafkaStreams
@Configuration
public class KafkaStreamsConfig {

    private final KafkaNotificationProperties kafkaNotificationProperties;

    @Autowired
    private KafkaStreamProperties kafkaStreamProperties;

    public KafkaStreamsConfig(KafkaNotificationProperties kafkaNotificationProperties) {
        this.kafkaNotificationProperties = kafkaNotificationProperties;
    }

    @Bean
    public GlobalKTable<String, UserPreferences> preferencesTable(StreamsBuilder builder, ObjectMapper objectMapper) {
        // Création d'une KTable avec son store associé pour pouvoir accéder au topic des préférences utilisateur
        UserPreferencesSerde prefsSerde = new UserPreferencesSerde(objectMapper);
        return builder.globalTable(kafkaNotificationProperties.getTopic(), Consumed.with(Serdes.String(), prefsSerde),
                Materialized.<String, UserPreferences, KeyValueStore<Bytes, byte[]>>as(kafkaNotificationProperties.getStore())
                        .withKeySerde(Serdes.String())
                        .withValueSerde(prefsSerde)
        );
    }

    @Bean(name = "defaultKafkaStreamsConfig")
    public KafkaStreamsConfiguration defaultKafkaStreamsConfig() {
        Map<String, Object> props = new HashMap<>();
        props.put(StreamsConfig.APPLICATION_ID_CONFIG, kafkaStreamProperties.getApplicationId());
        props.put(StreamsConfig.BOOTSTRAP_SERVERS_CONFIG, kafkaStreamProperties.getBootstrapServers());
        // TODO : peu importe les types qu'on met ici ça à l'air de fonctionner, c'est étrange
        props.put(StreamsConfig.DEFAULT_KEY_SERDE_CLASS_CONFIG, Serdes.String().getClass());
        props.put(StreamsConfig.DEFAULT_VALUE_SERDE_CLASS_CONFIG, Serdes.ByteArray().getClass());
        props.put(StreamsConfig.REPLICATION_FACTOR_CONFIG, kafkaStreamProperties.getReplicationFactor());
        if(kafkaStreamProperties.getStateDir().isBlank()){
            props.put(StreamsConfig.STATE_DIR_CONFIG, "/tmp/kafka-streams/" + kafkaStreamProperties.getApplicationId() + "-" + UUID.randomUUID());
        } else {
            props.put(StreamsConfig.STATE_DIR_CONFIG, kafkaStreamProperties.getStateDir());
        }
        props.put(StreamsConfig.SECURITY_PROTOCOL_CONFIG, kafkaStreamProperties.getSecurityProtocol());
        props.put("sasl.mechanism", kafkaStreamProperties.getSaslMechanism());
        props.put("sasl.jaas.config", kafkaStreamProperties.getJaasConfig());
        return new KafkaStreamsConfiguration(props);
    }
}
