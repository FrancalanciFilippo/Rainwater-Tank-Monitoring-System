#ifndef USERINTERFACE_H
#define USERINTERFACE_H

#include <Arduino.h>
#include <LiquidCrystal_I2C.h>
class UserInterface {
    public:
        UserInterface(int lcd_addr, int lcd_cols, int lcd_rows);
        void init();
        void displayMessage(const String &message, int row);
    private:
        LiquidCrystal_I2C* lcd;
        int rows;
        int cols;
        int lcdAddress;
        void clear(int row);
};

#endif