/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package app;

import controller.InventoryController;
import javax.swing.SwingUtilities;
import view.Inventory;

public class RunInventory {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Inventory inv = new Inventory();
            new InventoryController(inv, () -> System.exit(0)).init();
            inv.setLocationRelativeTo(null);
            inv.setVisible(true);
        });
    }
}