# Tank Game
## A rock-paper-scissors themed tank battle game featuring three unique maps (Open Arena, Maze, Fortress), strategic power-ups, and intense two-player combat. Each tank starts with 100 HP and 3 lives (300 total). Players also collect power-ups including Rock Shield (70% damage reduction for 15s), Lightning Speed (80% speed boost for 10s), Scissors Damage (2x bullet damage for 10s), and Paper Health (instant +50 HP restoration).

### Version of Java Used : 21.0.7

### Building the JAR
1.	Compile with javac TankWarsGame.java
2.	Create a MANIFEST.MF with Main-Class: TankWarsGame
3.	Create the JAR with jar cfm TankWarsGame.jar MANIFEST.MF *.class
4.	Run java -jar TankWarsGame.jar

### To Run the Built JAR
cd TankWarsGame
cd src
javac TankWarsGame.java


## Controls:

|               | Player 1  | Player 2    |
|---------------|-----------|-------------|
|  Forward      | W         | Up arrow    |
|  Backward     | S         | Down arrow  |
|  Rotate left  | A         | Left arrow  |
|  Rotate Right | D         | Right arrow |
|  Shoot        | Space bar | Enter       |


