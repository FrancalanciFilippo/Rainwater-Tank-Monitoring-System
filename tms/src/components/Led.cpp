#include "Led.h"

Led::Led(int pin){
    this->pin = pin;
    this->state = false;
}
void Led::init(){
    pinMode(pin, OUTPUT);
    off();
}

void Led::on(){
    digitalWrite(pin, HIGH);
    state = true;
}

void Led::off(){
    digitalWrite(pin, LOW);
    state = false;
}

void Led::toggle(){
    if(state){
        off();
    } else {
        on();
    }
}

bool Led::getState(){
    return state;
}