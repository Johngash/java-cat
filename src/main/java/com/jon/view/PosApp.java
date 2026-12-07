package com.jon.view;

import com.jon.dao.UserDao;
import com.jon.dao.jdbc.UserDaoJdbc;
import com.jon.model.Role;
import com.jon.model.User;
import com.jon.util.PasswordHasher;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.SQLException;

/**
 * Main JavaFX application entry point for the Ndagani Agrovet POS client.
 */
public class PosApp extends Application {

    @Override
    public void start(Stage primaryStage) throws IOException {
        seedDefaultUsersAsync();
        showLoginScreen(primaryStage);
    }

    /**
     * Displays the login screen on {@code stage}.
     */
    public static void showLoginScreen(Stage stage) throws IOException {
        FXMLLoader loader = new FXMLLoader(PosApp.class.getResource("login.fxml"));
        Parent root = loader.load();
        stage.setTitle("Ndagani Agrovet POS - Login");
        stage.setScene(new Scene(root));
        stage.setResizable(false);
        stage.centerOnScreen();
        stage.show();
    }

    /**
     * Transitions {@code stage} to the role-aware main POS window for {@code user}.
     */
    public static void showMainScreen(Stage stage, User user) throws IOException {
        FXMLLoader loader = new FXMLLoader(PosApp.class.getResource("main.fxml"));
        Parent root = loader.load();
        MainController controller = loader.getController();
        controller.setCurrentUser(user);

        stage.setTitle("Ndagani Agrovet POS - " + user.getUsername() + " (" + user.getRole() + ")");
        stage.setScene(new Scene(root));
        stage.setResizable(true);
        stage.centerOnScreen();
        stage.show();
    }

    private static void seedDefaultUsersAsync() {
        Thread seeder = new Thread(() -> {
            UserDao userDao = new UserDaoJdbc();
            try {
                if (userDao.findAll().isEmpty()) {
                    userDao.insert(new User("cashier", PasswordHasher.hash("cashier123"), Role.CASHIER));
                    userDao.insert(new User("supervisor", PasswordHasher.hash("super123"), Role.SUPERVISOR));
                    userDao.insert(new User("admin", PasswordHasher.hash("admin123"), Role.ADMIN));
                }
            } catch (SQLException ignored) {
                // Login screen handles database connectivity feedback on login attempt.
            }
        }, "default-user-seeder");
        seeder.setDaemon(true);
        seeder.start();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
