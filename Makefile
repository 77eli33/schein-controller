.PHONY: build run

build:
	mkdir -p build/classes
	javac --release 8 -cp lib/EasyModbusJava.jar -d build/classes src/*.java

run: build
	java -cp build/classes:lib/EasyModbusJava.jar main
