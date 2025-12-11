package com.healthcheck.repository;

import com.healthcheck.model.ServerPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

@Repository
public class ServerPortRepository {

    private static final Logger logger = LoggerFactory.getLogger(ServerPortRepository.class);

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private static final String QUERY =
            "SELECT V_APPSERVERIP, N_PORT_NUM, V_PORT_NAME, V_ISPRIMARY FROM SETUP_PORTS WHERE V_ISPRIMARY = 'Y' AND V_PORT_NAME = 'JAVA_PORT'";

    public List<ServerPort> findPrimaryJavaPorts() {
        logger.info("Fetching primary Java ports from database");

        try {
            List<ServerPort> ports = jdbcTemplate.query(QUERY, new ServerPortRowMapper());
            logger.info("Found {} primary Java port(s)", ports.size());
            return ports;
        } catch (Exception e) {
            logger.error("Error fetching ports from database: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to fetch server ports from database", e);
        }
    }

    private static class ServerPortRowMapper implements RowMapper<ServerPort> {
        @Override
        public ServerPort mapRow(ResultSet rs, int rowNum) throws SQLException {
            ServerPort port = new ServerPort();
            port.setAppServerIp(rs.getString("V_APPSERVERIP"));
            port.setPortNum(rs.getInt("N_PORT_NUM"));
            port.setPortName(rs.getString("V_PORT_NAME"));
            port.setIsPrimary(rs.getString("V_ISPRIMARY"));
            return port;
        }
    }
}