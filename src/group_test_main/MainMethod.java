/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package group_test_main;
import controller.ReportController;
import view.Report_Nawaraj;
/**
 * Opens the reports screen.
 *
 * @author Nawaraj
 */
public class MainMethod {
    public static void main(String[] args) {
        new ReportController(new Report_Nawaraj()).open();
    }
}