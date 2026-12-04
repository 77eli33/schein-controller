.PHONY: build run jar

build:
	mkdir -p build/classes
	javac --release 8 -cp lib/EasyModbusJava.jar -d build/classes src/*.java

run: build
	java -cp build/classes:lib/EasyModbusJava.jar main $(RUN_ARGS)

# Runnable JAR for the lab computer: copy the whole folder build/deploy
jar: build
	mkdir -p build/deploy/lib
	cp lib/EasyModbusJava.jar build/deploy/lib/
	jar cfm build/deploy/aufzug.jar manifest.txt -C build/classes .

ifeq ($(firstword $(MAKECMDGOALS)),run)
RUN_ARGS := $(wordlist 2,$(words $(MAKECMDGOALS)),$(MAKECMDGOALS))

# Treat extra words after "run" as arguments instead of build targets.
%:
	@:
endif
