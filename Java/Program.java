import java.util.*;

// 1. Şehir (Düğüm) Yapısı
class City {
    public int Id;
    public double X;
    public double Y;

    public City(int id, double x, double y) {
        Id = id;
        X = x;
        Y = y;
    }
}

// 2. Karınca Yapısı
class Ant {
    private int _numberOfCities;
    private Random _random;
    public int[] Path;
    public double PathLength;

    public Ant(int numberOfCities, Random random) {
        _numberOfCities = numberOfCities;
        _random = random;
        Path = new int[_numberOfCities];
        PathLength = 0.0;
    }

    // Karıncanın bir yol oluşturmasını sağlar
    public void FindPath(City[] cities, double[][] pheromones, double alpha, double beta) {
        // Başlangıç şehrini rastgele seç
        int startCity = _random.nextInt(_numberOfCities);
        List<Integer> visitedCities = new ArrayList<>();
        visitedCities.add(startCity);
        Path[0] = startCity;

        int currentCity = startCity;

        // Tüm şehirleri gezene kadar devam et
        for (int i = 1; i < _numberOfCities; i++) {
            int nextCity = ChooseNextCity(currentCity, visitedCities, cities, pheromones, alpha, beta);
            Path[i] = nextCity;
            visitedCities.add(nextCity);
            currentCity = nextCity;
        }
        
        // Yol uzunluğunu hesapla (TSP'de başlangıç şehrine geri dönüş dahil)
        CalculatePathLength(cities);
    }

    // Sonraki şehri seçmek için olasılık hesaplaması (Roulette Wheel Selection)
    private int ChooseNextCity(int currentCity, List<Integer> visitedCities, City[] cities, double[][] pheromones, double alpha, double beta) {
        // Ziyaret edilmemiş komşuları bul
        List<Integer> unvisited = new ArrayList<>();
        for (int i = 0; i < _numberOfCities; i++) {
            if (!visitedCities.contains(i)) {
                unvisited.add(i);
            }
        }

        if (unvisited.size() == 0) return Path[0]; // Döngüyü tamamlamak için başlangıç şehrine geri dön

        double totalProb = 0.0;
        double[] probabilities = new double[_numberOfCities];

        // Olasılıkları hesapla: P(i,j) = (Tau(i,j)^alpha) * (Eta(i,j)^beta)
        for (int j = 0; j < _numberOfCities; j++) {
            if (unvisited.contains(j)) {
                // Eta (sezgisellik) genellikle 1 / mesafe'dir (1 / Distance(i,j))
                double distance = GetDistance(cities[currentCity], cities[j]);
                double visibility = 1.0 / distance; 
                
                // Feromon ve Görünürlük çarpımını hesapla
                double prob = Math.pow(pheromones[currentCity][j], alpha) * Math.pow(visibility, beta);
                probabilities[j] = prob;
                totalProb += prob;
            } else {
                probabilities[j] = 0.0;
            }
        }

        // Rulet Tekerleği Seçimi (Seçimin rastgele ama ağırlıklı olması)
        double r = _random.nextDouble() * totalProb;
        double cumulativeProb = 0.0;

        for (int j = 0; j < _numberOfCities; j++) {
            if (probabilities[j] > 0) {
                cumulativeProb += probabilities[j];
                if (cumulativeProb >= r) {
                    return j;
                }
            }
        }

        // Nadiren buraya düşülür, son ziyaret edilmemiş şehri döndür
        return unvisited.get(_random.nextInt(unvisited.size())); 
    }

    // Yolun toplam uzunluğunu hesaplar
    public void CalculatePathLength(City[] cities) {
        PathLength = 0.0;
        for (int i = 0; i < _numberOfCities; i++) {
            int fromCity = Path[i];
            int toCity = Path[(i + 1) % _numberOfCities]; // Son şehirden ilk şehre dönüş
            PathLength += GetDistance(cities[fromCity], cities[toCity]);
        }
    }

    // İki şehir arasındaki mesafeyi hesapla (Öklid Mesafesi)
    private double GetDistance(City city1, City city2) {
        return Math.sqrt(Math.pow(city1.X - city2.X, 2) + Math.pow(city1.Y - city2.Y, 2));
    }
}

// 3. ACO Algoritması Ana Sınıfı
class AntColonyOptimization {
    private int _numberOfCities;
    private int _numberOfAnts;
    private int _maxIterations;
    private double _initialPheromone;
    private double _alpha; // Feromonun önemi
    private double _beta;  // Görünürlüğün (mesafe) önemi
    private double _rho;   // Feromon buharlaşma oranı (0 < rho < 1)
    private double _Q;     // Feromon miktarı sabiti

    private City[] _cities;
    private double[][] _pheromones;
    private Ant[] _ants;
    private Random _random = new Random();

    public int[] BestPath;
    public double BestPathLength = Double.MAX_VALUE;

    public AntColonyOptimization(
        City[] cities, 
        int numberOfAnts, 
        int maxIterations, 
        double initialPheromone,
        double alpha, 
        double beta, 
        double rho, 
        double q) {
        _cities = cities;
        _numberOfCities = cities.length;
        _numberOfAnts = numberOfAnts;
        _maxIterations = maxIterations;
        _initialPheromone = initialPheromone;
        _alpha = alpha;
        _beta = beta;
        _rho = rho;
        _Q = q;

        Initialize();
    }

    private void Initialize() {
        // Feromon matrisini başlangıç değeri ile doldur
        _pheromones = new double[_numberOfCities][_numberOfCities];
        for (int i = 0; i < _numberOfCities; i++)
            for (int j = 0; j < _numberOfCities; j++)
                _pheromones[i][j] = _initialPheromone;

        // Karıncaları oluştur
        _ants = new Ant[_numberOfAnts];
        for (int i = 0; i < _numberOfAnts; i++)
            _ants[i] = new Ant(_numberOfCities, _random);
    }

    public void Solve() {
        for (int iter = 0; iter < _maxIterations; iter++) {
            // 1. Karıncaların yollarını oluşturması
            for (Ant ant : _ants) {
                ant.FindPath(_cities, _pheromones, _alpha, _beta);
                
                // En iyi yolu kontrol et
                if (ant.PathLength < BestPathLength) {
                    BestPathLength = ant.PathLength;
                    BestPath = ant.Path.clone();
                    System.out.println("İterasyon " + iter + ": Yeni En İyi Yol Uzunluğu = " + String.format("%.2f", BestPathLength));
                }
            }

            // 2. Feromonları güncelle
            UpdatePheromones();
        }
    }

    private void UpdatePheromones() {
        // Feromon Buharlaşması: Tau(i,j) = (1 - rho) * Tau(i,j)
        for (int i = 0; i < _numberOfCities; i++)
            for (int j = 0; j < _numberOfCities; j++)
                _pheromones[i][j] *= (1.0 - _rho);

        // Feromon Depolama: Tau(i,j) = Tau(i,j) + Sum(Delta_Tau(i,j,k))
        for (Ant ant : _ants) {
            double pheromoneDeposit = _Q / ant.PathLength; // Daha kısa yol, daha fazla feromon

            for (int i = 0; i < _numberOfCities; i++) {
                int fromCity = ant.Path[i];
                int toCity = ant.Path[(i + 1) % _numberOfCities];
                
                // Feromon ekle
                _pheromones[fromCity][toCity] += pheromoneDeposit;
                // Simetrik bir problemse geri yolu da güncelle
                _pheromones[toCity][fromCity] += pheromoneDeposit;
            }
        }
    }
}

// 4. Ana Program (Örnek Kullanım)
public class Program {
    public static void main(String[] args) {
        // Örnek Şehir Verileri
        City[] exampleCities = new City[] {
            new City(0, 10, 10), // A
            new City(1, 20, 50), // B
            new City(2, 50, 20), // C
            new City(3, 70, 70), // D
            new City(4, 90, 40)  // E
        };

        // ACO Parametreleri
        int numberOfAnts = 10;
        int maxIterations = 100;
        double initialPheromone = 1.0;
        double alpha = 1.0; // Feromonun kuvveti
        double beta = 2.0;  // Görünürlüğün kuvveti
        double rho = 0.1;   // Buharlaşma oranı (10%)
        double Q = 100.0;   // Feromon sabiti

        AntColonyOptimization aco = new AntColonyOptimization(
            exampleCities,
            numberOfAnts,
            maxIterations,
            initialPheromone,
            alpha,
            beta,
            rho,
            Q
        );

        System.out.println("Karınca Kolonisi Optimizasyonu Başlatılıyor...");
        aco.Solve();

        System.out.println("\n--- Sonuç ---");
        System.out.println("En İyi Yol Uzunluğu: " + String.format("%.2f", aco.BestPathLength));
        System.out.print("En İyi Yol: ");
        for (int i = 0; i < aco.BestPath.length; i++) {
            System.out.print(aco.BestPath[i]);
            if (i < aco.BestPath.length - 1) {
                System.out.print(" -> ");
            }
        }
        System.out.println(" -> " + aco.BestPath[0]);
    }
}