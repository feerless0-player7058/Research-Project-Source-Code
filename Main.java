package com.template;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class Main extends Application
{
    @Override
    public void start(Stage stage) throws Exception
    {
        FXMLLoader loader = new FXMLLoader(Main.class.getResource("scheduler.fxml"));
        Scene scene = new Scene(loader.load(), 560, 640);
        stage.setTitle("Campus Computer Scheduler");
        stage.setScene(scene);   // you were missing this
        stage.show();            // and this, so the window never would have appeared
    }

    public static void main(String[] args)
    {
        launch();
    }
}