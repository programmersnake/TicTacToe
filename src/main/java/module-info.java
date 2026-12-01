module com.dkostin.tictactoe {
    requires static lombok;

    requires java.desktop;
    requires java.xml;
    requires java.naming;
    requires java.management;

    requires javafx.controls;
    requires javafx.graphics;
    requires javafx.fxml;

    requires org.slf4j;

    exports com.dkostin.tictactoe;
    exports com.dkostin.tictactoe.ai;
    exports com.dkostin.tictactoe.audio;
    exports com.dkostin.tictactoe.config;
    exports com.dkostin.tictactoe.controller;
    exports com.dkostin.tictactoe.engine;
    exports com.dkostin.tictactoe.model;
    exports com.dkostin.tictactoe.render;
    exports com.dkostin.tictactoe.util;

    opens com.dkostin.tictactoe to javafx.graphics, javafx.fxml;
    opens com.dkostin.tictactoe.controller to javafx.fxml;
}
