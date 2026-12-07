package com.jon.view;

import com.jon.dao.UserDao;
import com.jon.dao.jdbc.UserDaoJdbc;
import com.jon.model.User;
import com.jon.util.PasswordHasher;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;
import java.util.Optional;

/**
 * Controller for the login screen with PBKDF2 password verification and 30-second lockout after 3 failures.
 */
public class LoginController {
    private static final int MAX_ATTEMPTS = 3;
    private static final int LOCKOUT_SECONDS = 30;

    @FXML
    private TextField usernameField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private Label statusLabel;
    @FXML
    private Button loginButton;
    @FXML
    private ProgressIndicator loginProgress;

    private final UserDao userDao = new UserDaoJdbc();
    private int failedAttempts = 0;
    private boolean lockedOut = false;
    private Timeline lockoutTimeline;

    @FXML
    private void handleLogin() {
        if (lockedOut) {
            return;
        }

        String username = usernameField.getText() != null ? usernameField.getText().trim() : "";
        String password = passwordField.getText() != null ? passwordField.getText() : "";

        if (username.isEmpty() || password.isEmpty()) {
            statusLabel.setText("Enter both username and password.");
            return;
        }

        setLoading(true);
        statusLabel.setText("");

        Task<Optional<User>> authTask = new Task<>() {
            @Override
            protected Optional<User> call() throws Exception {
                Optional<User> found = userDao.findByUsername(username);
                if (found.isPresent() && PasswordHasher.verify(password, found.get().getPasswordHash())) {
                    return found;
                }
                return Optional.empty();
            }
        };

        authTask.setOnSucceeded(event -> {
            setLoading(false);
            Optional<User> result = authTask.getValue();
            if (result.isPresent()) {
                failedAttempts = 0;
                openMainWindow(result.get());
            } else {
                handleFailedAttempt();
            }
        });

        authTask.setOnFailed(event -> {
            setLoading(false);
            Throwable ex = authTask.getException();
            String message = ex != null ? ex.getMessage() : "Unknown database error";
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Database Error");
            alert.setHeaderText("Could not verify credentials");
            alert.setContentText(message);
            alert.showAndWait();
        });

        Thread worker = new Thread(authTask, "login-auth-thread");
        worker.setDaemon(true);
        worker.start();
    }

    private void handleFailedAttempt() {
        failedAttempts++;
        passwordField.clear();
        if (failedAttempts >= MAX_ATTEMPTS) {
            startLockout();
        } else {
            int remaining = MAX_ATTEMPTS - failedAttempts;
            statusLabel.setText("Invalid username or password (" + remaining + " attempt(s) remaining).");
        }
    }

    private void startLockout() {
        lockedOut = true;
        loginButton.setDisable(true);
        final int[] secondsLeft = {LOCKOUT_SECONDS};
        statusLabel.setText("Too many failed attempts. Login disabled for " + secondsLeft[0] + "s.");

        if (lockoutTimeline != null) {
            lockoutTimeline.stop();
        }
        lockoutTimeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            secondsLeft[0]--;
            if (secondsLeft[0] <= 0) {
                lockoutTimeline.stop();
                lockedOut = false;
                failedAttempts = 0;
                loginButton.setDisable(false);
                statusLabel.setText("You may try logging in again.");
            } else {
                statusLabel.setText("Too many failed attempts. Login disabled for " + secondsLeft[0] + "s.");
            }
        }));
        lockoutTimeline.setCycleCount(LOCKOUT_SECONDS);
        lockoutTimeline.play();
    }

    private void openMainWindow(User user) {
        try {
            Stage stage = (Stage) loginButton.getScene().getWindow();
            PosApp.showMainScreen(stage, user);
        } catch (IOException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Navigation Error");
            alert.setHeaderText("Unable to open POS screen");
            alert.setContentText(e.getMessage());
            alert.showAndWait();
        }
    }

    private void setLoading(boolean loading) {
        loginProgress.setVisible(loading);
        loginProgress.setManaged(loading);
        loginButton.setDisable(loading || lockedOut);
    }
}
