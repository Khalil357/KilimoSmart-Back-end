"""
KilimoSmart Crop Disease Vision Trainer (PyTorch + timm MobileNetV3-Small -> ONNX).

Run for $0 on Google Colab or Kaggle free T4 GPU:
    pip install torch torchvision timm onnx
    python training/train_crop_vision_onnx.py --data-dir /kaggle/input/plantvillage --epochs 12 --output-dir models

Dataset directory structure (ImageFolder):
    data-dir/
      Maize_Fall_Armyworm/
      Maize_Lethal_Necrosis/
      Tomato_Late_Blight/
      Tomato_Tuta_Absoluta/
      Cassava_Mosaic_Disease/
      Bean_Rust/
      Healthy/
"""
import argparse
import json
from pathlib import Path


def train_and_export(data_dir: Path, output_dir: Path, epochs: int, batch_size: int, lr: float) -> None:
    import torch
    import torch.nn as nn
    from torch.utils.data import DataLoader, random_split
    from torchvision import datasets, transforms
    import timm

    device = torch.device("cuda" if torch.cuda.is_available() else "cpu")
    print(f"Training MobileNetV3-Small on device: {device}")

    train_tf = transforms.Compose([
        transforms.RandomResizedCrop(224, scale=(0.75, 1.0)),
        transforms.RandomHorizontalFlip(),
        transforms.ColorJitter(brightness=0.2, contrast=0.2, saturation=0.2),
        transforms.ToTensor(),
        transforms.Normalize([0.485, 0.456, 0.406], [0.229, 0.224, 0.225]),
    ])

    full_ds = datasets.ImageFolder(str(data_dir), transform=train_tf)
    class_names = full_ds.classes
    val_size = max(1, int(0.15 * len(full_ds)))
    train_size = len(full_ds) - val_size
    train_ds, val_ds = random_split(full_ds, [train_size, val_size])

    train_loader = DataLoader(train_ds, batch_size=batch_size, shuffle=True, num_workers=2)
    val_loader = DataLoader(val_ds, batch_size=batch_size, shuffle=False, num_workers=2)

    model = timm.create_model("mobilenetv3_small_100", pretrained=True, num_classes=len(class_names))
    model.to(device)

    criterion = nn.CrossEntropyLoss()
    optimizer = torch.optim.AdamW(model.parameters(), lr=lr, weight_decay=1e-4)

    for epoch in range(1, epochs + 1):
        model.train()
        running_loss = 0.0
        for imgs, labels in train_loader:
            imgs, labels = imgs.to(device), labels.to(device)
            optimizer.zero_grad()
            loss = criterion(model(imgs), labels)
            loss.backward()
            optimizer.step()
            running_loss += loss.item()

        model.eval()
        correct = 0
        total = 0
        with torch.no_grad():
            for imgs, labels in val_loader:
                imgs, labels = imgs.to(device), labels.to(device)
                preds = model(imgs).argmax(dim=1)
                correct += int((preds == labels).sum().item())
                total += labels.size(0)
        acc = (correct / max(1, total)) * 100.0
        print(f"Epoch {epoch}/{epochs} | train_loss={running_loss/len(train_loader):.4f} | val_acc={acc:.2f}%")

    output_dir.mkdir(parents=True, exist_ok=True)
    onnx_path = output_dir / "crop_disease_mobilenetv3.onnx"
    labels_path = output_dir / "class_labels.json"

    model.eval().cpu()
    dummy = torch.randn(1, 3, 224, 224)
    torch.onnx.export(
        model,
        dummy,
        str(onnx_path),
        input_names=["image"],
        output_names=["logits"],
        dynamic_axes={"image": {0: "batch"}, "logits": {0: "batch"}},
        opset_version=17,
    )
    labels_path.write_text(json.dumps(class_names, indent=2), encoding="utf-8")
    print(f"Exported ONNX model to {onnx_path} and labels to {labels_path}")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description="Train KilimoSmart Crop Disease ONNX Model")
    parser.add_argument("--data-dir", type=Path, required=True)
    parser.add_argument("--output-dir", type=Path, default=Path("models"))
    parser.add_argument("--epochs", type=int, default=12)
    parser.add_argument("--batch-size", type=int, default=32)
    parser.add_argument("--lr", type=float, default=3e-4)
    args = parser.parse_args()
    train_and_export(args.data_dir, args.output_dir, args.epochs, args.batch_size, args.lr)
