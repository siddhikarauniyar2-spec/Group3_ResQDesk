/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package app;

import controller.AllocationController;
import controller.InventoryController;
import controller.MyRequestController;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import view.MyRequest;

public class RunMyRequest {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(RunMyRequest::showMyRequest);
    }

    public static void showMyRequest() {
        MyRequest page = new MyRequest();
        new MyRequestController(page, () -> System.exit(0), name ->
                JOptionPane.showMessageDialog(page, name + " page is coming soon.")
        ).init();
        page.setLocationRelativeTo(null);
        page.setVisible(true);
    }
}
