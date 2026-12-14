#include "UserInterface.h"

UserInterface::UserInterface(int lcd_addr, int lcd_cols, int lcd_rows) {
    this->lcdAddress = lcd_addr;
    this->cols = lcd_cols;
    this->rows = lcd_rows;
}

void UserInterface::init() {
    lcd = new LiquidCrystal_I2C(lcdAddress, cols, rows);
    lcd->init();
    lcd->backlight();
}

void UserInterface::clear(int row) {
    lcd->setCursor(0, row-1);
    lcd->print("                ");
}

void UserInterface::displayMessage(const String &message, int row){
    clear(row);
    lcd->setCursor(0, row-1);
    lcd->print(message);
}