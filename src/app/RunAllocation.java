/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package app;

import controller.AllocationController;
import controller.InventoryController;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import view.Inventory;
import view.ResourceManagement;

public class RunAllocation {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(RunAllocation::showAllocation);
    }

    public static void showAllocation() {
        ResourceManagement page = new ResourceManagement();
        new AllocationController(page, () -> System.exit(0), name -> {
            if (name.equalsIgnoreCase("Inventory")) {
                page.dispose();
                Inventory inv = new Inventory();
                new InventoryController(inv, () -> System.exit(0)).init();
                inv.setLocationRelativeTo(null);
                inv.setVisible(true);
            } else {
                JOptionPane.showMessageDialog(page, name + " page is coming soon.");
            }
        }).init();
        page.setLocationRelativeTo(null);
        page.setVisible(true);
    }
}
