server:
  port: 8080

spring:
  datasource:
    url: jdbc:mysql://localhost:3306/game_review_analysis?useUnicode=true&characterEncoding=utf-8&useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true
    username: root
    password: root
    driver-class-name: com.mysql.cj.jdbc.Driver
    hikari:
      connection-timeout: 30000
      validation-timeout: 5000
      max-lifetime: 1800000
      leak-detection-threshold: 60000
      maximum-pool-size: 10
      minimum-idle: 5
      idle-timeout: 600000
      pool-name: GameReviewHikariCP

  servlet:
    multipart:
      max-file-size: 50MB
      max-request-size: 50MB

mybatis:
  mapper-locations: classpath:mapper/*.xml
  type-aliases-package: com.gameanalysis.entity
  configuration:
    map-underscore-to-camel-case: true
    log-impl: org.apache.ibatis.logging.stdout.StdOutImpl

logging:
  level:
    com.gameanalysis: debug
    org.springframework.web: info

hanlp:
  root: classpath:
  enable-place-recognition: true
  enable-name-recognition: true
  enable-translated-name-recognition: true
  enable-japanese-name-recognition: true
