import pygame
import random
import sys
import neat
import os
import pickle

# Initialize Pygame
pygame.init()

# Constants
SCREEN_WIDTH = 400
SCREEN_HEIGHT = 600
BIRD_WIDTH = 34
BIRD_HEIGHT = 24
PIPE_WIDTH = 52
PIPE_GAP = 150
GRAVITY = 0.5
JUMP_STRENGTH = -8
PIPE_SPEED = 3

# Colors
WHITE = (255, 255, 255)
BLACK = (0, 0, 0)
GREEN = (0, 255, 0)

class Bird:
    def __init__(self, x=50, y=SCREEN_HEIGHT // 2):
        self.x = x
        self.y = y
        self.velocity = 0

    def jump(self):
        self.velocity = JUMP_STRENGTH

    def update(self):
        self.velocity += GRAVITY
        self.y += self.velocity

    def draw(self, screen):
        pygame.draw.rect(screen, BLACK, (self.x, self.y, BIRD_WIDTH, BIRD_HEIGHT))

class Pipe:
    def __init__(self, x):
        self.x = x
        self.height = random.randint(50, SCREEN_HEIGHT - PIPE_GAP - 50)
        self.passed = False

    def update(self):
        self.x -= PIPE_SPEED

    def draw(self, screen):
        # Top pipe
        pygame.draw.rect(screen, GREEN, (self.x, 0, PIPE_WIDTH, self.height))
        # Bottom pipe
        pygame.draw.rect(screen, GREEN, (self.x, self.height + PIPE_GAP, PIPE_WIDTH, SCREEN_HEIGHT - self.height - PIPE_GAP))

    def collide(self, bird):
        # Check collision with top pipe
        if bird.x + BIRD_WIDTH > self.x and bird.x < self.x + PIPE_WIDTH:
            if bird.y < self.height or bird.y + BIRD_HEIGHT > self.height + PIPE_GAP:
                return True
        return False

def eval_genomes(genomes, config):
    # Create neural networks
    nets = []
    birds = []
    ge = []

    for genome_id, genome in genomes:
        genome.fitness = 0
        net = neat.nn.FeedForwardNetwork.create(genome, config)
        nets.append(net)
        birds.append(Bird())
        ge.append(genome)

    # Game setup
    screen = pygame.display.set_mode((SCREEN_WIDTH, SCREEN_HEIGHT))
    pygame.display.set_caption("Flappy Bird AI Training")
    clock = pygame.time.Clock()
    font = pygame.font.Font(None, 24)

    pipes = [Pipe(SCREEN_WIDTH)]
    score = 0

    run = True
    while run and len(birds) > 0:
        clock.tick(60)

        for event in pygame.event.get():
            if event.type == pygame.QUIT:
                run = False
                pygame.quit()
                sys.exit()

        # Update pipes
        for pipe in pipes:
            pipe.update()

        # Remove off-screen pipes
        pipes = [pipe for pipe in pipes if pipe.x > -PIPE_WIDTH]

        # Add new pipe
        if len(pipes) == 0 or pipes[-1].x < SCREEN_WIDTH - 200:
            pipes.append(Pipe(SCREEN_WIDTH))

        # Get next pipe for AI input
        pipe_ind = 0
        if len(pipes) > 1 and birds[0].x > pipes[0].x + PIPE_WIDTH:
            pipe_ind = 1

        for x, bird in enumerate(birds):
            # AI decision
            output = nets[x].activate((
                bird.y,  # Bird Y position
                abs(bird.y - pipes[pipe_ind].height),  # Distance to top pipe
                abs(bird.y - (pipes[pipe_ind].height + PIPE_GAP))  # Distance to bottom pipe
            ))

            if output[0] > 0.5:  # Jump if output > 0.5
                bird.jump()

        # Update birds and check collisions
        for x in range(len(birds) - 1, -1, -1):  # Iterate backwards to avoid index issues
            bird = birds[x]
            bird.update()

            alive = True

            # Check collisions
            for pipe in pipes:
                if pipe.collide(bird):
                    ge[x].fitness -= 1  # Penalty for collision
                    alive = False
                    break

            # Ground/ceiling collision
            if bird.y + BIRD_HEIGHT > SCREEN_HEIGHT or bird.y < 0:
                ge[x].fitness -= 1  # Penalty for hitting boundaries
                alive = False

            # Reward for surviving
            if alive:
                ge[x].fitness += 0.1

                # Reward for passing pipes
                for pipe in pipes:
                    if not pipe.passed and pipe.x + PIPE_WIDTH < bird.x:
                        pipe.passed = True
                        ge[x].fitness += 5  # Big reward for passing pipe
            else:
                # Remove dead bird immediately (safe because iterating backwards)
                birds.pop(x)
                nets.pop(x)
                ge.pop(x)

        # Draw everything
        screen.fill(WHITE)

        for pipe in pipes:
            pipe.draw(screen)

        for bird in birds:
            bird.draw(screen)

        # Draw info
        alive_text = font.render(f"Alive: {len(birds)}", True, BLACK)
        gen_text = font.render(f"Generation: {pygame.time.get_ticks() // 1000}", True, BLACK)
        screen.blit(alive_text, (10, 10))
        screen.blit(gen_text, (10, 40))

        pygame.display.flip()

        # End generation if all birds died
        if len(birds) == 0:
            break

def run_neat(config_file):
    config = neat.config.Config(neat.DefaultGenome, neat.DefaultReproduction,
                               neat.DefaultSpeciesSet, neat.DefaultStagnation,
                               config_file)

    p = neat.Population(config)

    p.add_reporter(neat.StdOutReporter(True))
    stats = neat.StatisticsReporter()
    p.add_reporter(stats)

    winner = p.run(eval_genomes, 3)  # Run for 50 generations

    print('\nBest genome:\n{!s}'.format(winner))

    # Save winner
    with open("winner.pkl", "wb") as f:
        pickle.dump(winner, f)

if __name__ == "__main__":
    local_dir = os.path.dirname(__file__)
    config_path = os.path.join(local_dir, "config.txt")
    run_neat(config_path)


