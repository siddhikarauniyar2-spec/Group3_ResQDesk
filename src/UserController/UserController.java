package UserController;

import dao.UserDao;
import model.UserData;
import javax.swing.JOptionPane;

public class UserController {

    UserDao userDao = new UserDao();

    public void registerUser(String username, String email, String password) {

        UserData user = new UserData(username, email, password);

        if (userDao.checkUser(user)) {
            JOptionPane.showMessageDialog(null,
                    "Username or Email already exists!");
        } else {
            userDao.signUp(user);
            JOptionPane.showMessageDialog(null,
                    "Registration Successful!");
        }
    }
}